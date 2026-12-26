package controller;

import domain.InstalledGame;
import domain.Pack;
import domain.Settings;
import domain.TrustedKeys;
import download.DownloadProgress;
import services.InstallService;
import store.Store;
import torrent.TorrentPackDownloader;
import ui.DownloadDialog;
import ui.InstallDialog;
import ui.LibraryUI;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;

/** Installing a pack from disk and downloading one. */
public class InstallController {

    private final LibraryUI view;
    private final InstallService installService;
    private final Store<Settings> settingsStore;
    private final LibraryController library;
    private final Predicate<Path> inUse;

    /**
     * @param inUse tells whether a pack file is still needed, so it is not offered for deletion
     */
    public InstallController(LibraryUI view, InstallService installService,
                             Store<Settings> settingsStore, LibraryController library,
                             Predicate<Path> inUse) {
        this.view = view;
        this.installService = installService;
        this.settingsStore = settingsStore;
        this.library = library;
        this.inUse = inUse;
        view.onInstall(this::install);
        view.onDownload(this::download);
    }

    private void install() {
        InstallDialog.show(view.window()).ifPresent(request -> {
            view.showBusy("Opening " + request.packFile().getFileName() + "...");
            Tasks.inBackground("install", () -> installPack(request.packFile(), request.skipHash()));
        });
    }

    private void download() {
        DownloadDialog.show(view.window()).ifPresent(source -> {
            view.showBusy("Downloading...");
            Tasks.inBackground("download", () -> downloadAndInstall(source));
        });
    }

    private void downloadAndInstall(String source) {
        Path packFile;
        try {
            Path folder = settingsStore.load().downloadsDir();
            TorrentPackDownloader downloader = new TorrentPackDownloader();
            // the total is only known once the download starts
            DownloadProgress progress = (done, total) ->
                    view.showProgress(total > 0 ? (int) (done * 100 / total) : 0);
            try (Pack pack = source.startsWith("magnet:")
                    ? downloader.download(source, folder, progress)
                    : downloader.download(new File(source), folder, progress)) {
                packFile = pack.file();
            }
        } catch (IOException | RuntimeException e) {
            fail("Download failed", e);
            return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        installPack(packFile, false);
    }

    // Runs on a background thread
    private void installPack(Path packFile, boolean skipHash) {
        try {
            Settings settings = settingsStore.load();
            String name;
            long size;
            try (Pack pack = Pack.open(packFile)) {
                name = pack.metadata().name();
                size = pack.contentSize();
            }

            view.showBusy("Installing " + name + "...");
            InstalledGame game = installService.install(packFile, settings.gameDir(name), skipHash,
                    key -> view.confirm(name + " was signed with a key you have not accepted before:\n\n"
                            + TrustedKeys.fingerprint(key)
                            + "\n\nInstall only if you trust whoever gave you this pack. Trust this key?"),
                    Tasks.percentOf(size, percent -> {
                        view.showProgress(percent);
                        if (percent == 100) {
                            // unpacking has no measure of its own
                            view.showBusy("Unpacking " + name + "...");
                        }
                    }));
            view.showReady(game.name() + " was installed.");
            library.showLibrary();
            offerToDelete(packFile, game.name());
        } catch (IOException | RuntimeException e) {
            fail("Install failed", e);
        }
    }

    // Runs on a background thread, after the game is installed
    private void offerToDelete(Path packFile, String name) {
        if (inUse.test(packFile)) {
            return;
        }
        try {
            long size = Files.size(packFile);
            if (view.confirm(name + " is installed. Delete the pack to free " + Tasks.size(size) + "?\n\n"
                    + packFile.toAbsolutePath() + "\n\nThe file is deleted for good, not sent to the Recycle Bin.",
                    "Delete pack", "Keep")) {
                Files.delete(packFile);
                view.showNotice("Pack deleted, " + Tasks.size(size) + " freed.");
            }
        } catch (IOException e) {
            view.showError("Could not delete the pack: " + Tasks.describe(e));
        }
    }

    private void fail(String what, Exception e) {
        view.showReady(what + ".");
        view.showError(what + ": " + Tasks.describe(e));
    }
}
