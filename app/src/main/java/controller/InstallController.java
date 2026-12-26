package controller;

import ui.utils.I18n;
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
            view.showBusy(I18n.t("install.opening", request.packFile().getFileName()));
            Tasks.inBackground("install", () -> installPack(request.packFile(), request.skipHash()));
        });
    }

    private void download() {
        DownloadDialog.show(view.window()).ifPresent(source -> {
            view.showBusy(I18n.t("download.busy"));
            Tasks.inBackground("download", () -> downloadAndInstall(source));
        });
    }

    private void downloadAndInstall(String source) {
        Path packFile;
        try {
            Path folder = settingsStore.load().downloadsDir();
            TorrentPackDownloader downloader = new TorrentPackDownloader();
            DownloadProgress progress = progressOfDownload();
            try (Pack pack = source.startsWith("magnet:")
                    ? downloader.download(source, folder, progress)
                    : downloader.download(new File(source), folder, progress)) {
                packFile = pack.file();
            }
        } catch (IOException | RuntimeException e) {
            fail(I18n.t("download.failed"), e);
            return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        installPack(packFile, false);
    }

    // Percentage, and a small line about the torrent; called several times a second
    private DownloadProgress progressOfDownload() {
        return new DownloadProgress() {
            private long done;
            private long total;

            // the total is only known once the download starts
            @Override
            public void update(long nowDone, long nowTotal) {
                done = nowDone;
                total = nowTotal;
                view.showProgress(total > 0 ? (int) (done * 100 / total) : 0);
            }

            @Override
            public void network(int peers, long bytesPerSecond) {
                if (peers == 0 && total == 0) {
                    view.showTorrent(I18n.t("torrent.searching"));
                    return;
                }
                String text = I18n.t("torrent.peers", peers) + "  \u00b7  " + Tasks.speed(bytesPerSecond);
                if (total > 0) {
                    text += "  \u00b7  " + I18n.t("torrent.of", Tasks.size(done), Tasks.size(total));
                    if (bytesPerSecond > 0) {
                        text += "  \u00b7  " + I18n.t("torrent.left", Tasks.time((total - done) / bytesPerSecond));
                    }
                }
                view.showTorrent(text);
            }
        };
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

            view.showBusy(I18n.t("install.busy", name));
            InstalledGame game = installService.install(packFile, settings.gameDir(name), skipHash,
                    key -> view.confirm(I18n.t("install.newKey", name, TrustedKeys.fingerprint(key))),
                    Tasks.percentOf(size, percent -> {
                        view.showProgress(percent);
                        if (percent == 100) {
                            // unpacking has no measure of its own
                            view.showBusy(I18n.t("install.unpacking", name));
                        }
                    }));
            view.showReady(I18n.t("install.done", game.name()));
            library.showLibrary();
            offerToDelete(packFile, game.name());
        } catch (IOException | RuntimeException e) {
            fail(I18n.t("install.failed"), e);
        }
    }

    // Runs on a background thread, after the game is installed
    private void offerToDelete(Path packFile, String name) {
        if (inUse.test(packFile)) {
            return;
        }
        try {
            long size = Files.size(packFile);
            if (view.confirm(I18n.t("delete.question", name, Tasks.size(size), packFile.toAbsolutePath()),
                    I18n.t("delete.yes"), I18n.t("delete.no"))) {
                Files.delete(packFile);
                view.showNotice(I18n.t("delete.done", Tasks.size(size)));
            }
        } catch (IOException e) {
            view.showError(I18n.t("delete.failed", Tasks.describe(e)));
        }
    }

    private void fail(String what, Exception e) {
        view.showReady(what + ".");
        view.showError(what + ": " + Tasks.describe(e));
    }
}
