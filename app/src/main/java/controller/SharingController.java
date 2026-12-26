package controller;

import ui.utils.I18n;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;
import torrent.PackSeeder;
import ui.SharingUI;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** The sharing screen: seeding packs through our own tracker. */
public class SharingController implements AutoCloseable {

    private final SharingUI view;
    private volatile PackSeeder seeder;
    private String seederAddress = "";

    public SharingController(SharingUI view) {
        this.view = view;
        view.onShare(this::share);
        view.onStop(this::stop);

        // keeps the numbers of connections and speed up to date
        Timeline refresh = new Timeline(new KeyFrame(Duration.seconds(2), e -> showShared()));
        refresh.setCycleCount(Animation.INDEFINITE);
        refresh.play();
    }

    @Override
    public void close() {
        if (seeder != null) {
            seeder.close();
        }
    }

    /** Whether packs are being seeded right now. */
    public boolean isSharing() {
        return seeder != null && !seeder.shared().isEmpty();
    }

    /** Whether this pack is being seeded, so its file is still needed. */
    public boolean isSharing(Path pack) {
        // the seeder writes <pack>.torrent next to each pack it shares
        Path torrent = Path.of(pack.toAbsolutePath().normalize() + ".torrent");
        return seeder != null && seeder.shared().stream()
                .anyMatch(shared -> shared.torrentFile().toAbsolutePath().normalize().equals(torrent));
    }

    private void share(Path pack) {
        view.showStatus(I18n.t("sharing.preparing", pack.getFileName()));
        String address = view.address();
        new Thread(() -> {
            try {
                startSeeder(address).share(pack);
                view.showStatus(I18n.t("sharing.ready"));
                showShared();
            } catch (IOException e) {
                view.showStatus(I18n.t("sharing.failed", e.getMessage()));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "share").start();
    }

    private void stop(String id) {
        seeder.stop(id);
        showShared();
        view.showStatus(I18n.t("sharing.stopped"));
    }

    private void showShared() {
        view.showShared(seeder == null ? List.of() : seeder.shared());
    }

    // Ports are only opened when something is first shared
    private synchronized PackSeeder startSeeder(String address) throws IOException {
        if (seeder == null || !seederAddress.equals(address) && seeder.shared().isEmpty()) {
            close();
            seeder = new PackSeeder(address, PackSeeder.defaultKeyFile());
            seederAddress = address;
        }
        return seeder;
    }
}
