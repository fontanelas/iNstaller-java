package download;

/** Called while downloading, with the bytes already received and the total size. */
public interface DownloadProgress {
    /**
     * Reports the current state of a download.
     *
     * @param done  bytes received
     * @param total size of the download in bytes
     */
    void update(long done, long total);
}
