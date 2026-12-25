package download;

/** Called while downloading, with the bytes already received and the total size. */
public interface DownloadProgress {
    void update(long done, long total);
}
