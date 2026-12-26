package torrent;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * A small private HTTP tracker. It only answers to addresses that carry the secret
 * key and only for torrents that were allowed, so it cannot be used by strangers.
 * IPv4 only.
 */
class Tracker implements AutoCloseable {

    private static final int INTERVAL_SECONDS = 60;
    private static final Duration FORGET_AFTER = Duration.ofSeconds(INTERVAL_SECONDS * 3L);
    private static final int MAX_PEERS = 50;

    private final String key;
    private final HttpServer server;
    private final ExecutorService threads = Executors.newFixedThreadPool(4, task -> {
        Thread thread = new Thread(task, "tracker");
        thread.setDaemon(true);
        return thread;
    });
    // info hash in hexadecimal to the torrent with that hash
    private final Map<String, Swarm> swarms = new ConcurrentHashMap<>();

    private record Peer(InetAddress address, int port, long seenAt) {
    }

    private record Swarm(InetSocketAddress host, Map<String, Peer> peers) {
    }

    /**
     * @param key  secret part of the announce address
     * @param port port to listen on; 0 picks a free one
     */
    Tracker(String key, int port) throws IOException {
        this.key = key;
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::answer);
        server.setExecutor(threads);
        server.start();
    }

    /** Address to put in a torrent; host is how the others reach this computer. */
    String announceUrl(String host) {
        // on localhost libtorrent only accepts paths that start with /announce
        return "http://" + host + ":" + server.getAddress().getPort() + "/announce/" + key;
    }

    /** Accepts a torrent; host is where this program is seeding it. */
    void allow(String infoHash, InetSocketAddress host) {
        swarms.put(infoHash, new Swarm(host, new ConcurrentHashMap<>()));
    }

    void forbid(String infoHash) {
        swarms.remove(infoHash);
    }

    @Override
    public void close() {
        server.stop(0);
        threads.shutdownNow();
    }

    private void answer(HttpExchange exchange) throws IOException {
        byte[] body;
        try {
            body = announce(exchange);
        } catch (IllegalArgumentException e) {
            body = failure("Bad request");
        }
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private byte[] announce(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestURI().getPath().equals("/announce/" + key)) {
            return failure("Not allowed");
        }
        Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());
        String hash = query.get("info_hash");
        String peerId = query.get("peer_id");
        if (hash == null || peerId == null) {
            return failure("Bad request");
        }
        Swarm swarm = swarms.get(HexFormat.of().formatHex(hash.getBytes(StandardCharsets.ISO_8859_1)));
        if (swarm == null) {
            return failure("Unknown torrent");
        }
        int port = Integer.parseInt(query.getOrDefault("port", ""));
        if (port < 1 || port > 65535) {
            return failure("Bad port");
        }

        // the address is taken from the connection, never from what the peer says
        InetAddress address = exchange.getRemoteAddress().getAddress();
        long now = System.nanoTime();
        swarm.peers().values().removeIf(peer -> now - peer.seenAt() > FORGET_AFTER.toNanos());
        if ("stopped".equals(query.get("event"))) {
            swarm.peers().remove(peerId);
        } else if (swarm.peers().size() < MAX_PEERS || swarm.peers().containsKey(peerId)) {
            swarm.peers().put(peerId, new Peer(address, port, now));
        }

        ByteArrayOutputStream peers = new ByteArrayOutputStream();
        add(peers, swarm.host().getAddress(), swarm.host().getPort());
        swarm.peers().forEach((id, peer) -> {
            if (!id.equals(peerId)) {
                add(peers, peer.address(), peer.port());
            }
        });

        ByteArrayOutputStream body = new ByteArrayOutputStream();
        write(body, "d8:intervali" + INTERVAL_SECONDS + "e5:peers" + peers.size() + ":");
        body.write(peers.toByteArray());
        write(body, "e");
        return body.toByteArray();
    }

    // Compact format: four bytes of address and two of port
    private static void add(ByteArrayOutputStream peers, InetAddress address, int port) {
        if (address instanceof Inet4Address) {
            peers.writeBytes(address.getAddress());
            peers.write(port >> 8);
            peers.write(port);
        }
    }

    // info_hash is raw bytes, so ISO 8859-1 keeps one character per byte
    private static Map<String, String> parse(String rawQuery) {
        Map<String, String> query = new HashMap<>();
        if (rawQuery == null) {
            return query;
        }
        for (String pair : rawQuery.split("&")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                query.put(pair.substring(0, equals), URLDecoder.decode(
                        pair.substring(equals + 1).replace("+", "%2B"), StandardCharsets.ISO_8859_1));
            }
        }
        return query;
    }

    private static byte[] failure(String reason) {
        return ("d14:failure reason" + reason.length() + ":" + reason + "e")
                .getBytes(StandardCharsets.US_ASCII);
    }

    private static void write(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }
}
