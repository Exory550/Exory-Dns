package com.exory550.dns.util;

import android.net.Uri;
import com.exory550.dns.provider.ProviderPicker;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;

/** Real round-trip time to a DNS server: a query over UDP, otherwise the TCP connect time. */
public final class Latency {
    private static final int TIMEOUT = 2000;

    private Latency() {
    }

    /** Milliseconds, or -1 if the server did not answer. */
    public static long measure(int method, String address, int port) {
        try {
            if (method == ProviderPicker.DNS_QUERY_METHOD_UDP) {
                // Standard query, one question: google.com, type A, class IN
                byte[] query = {0x12, 0x34, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0,
                        6, 'g', 'o', 'o', 'g', 'l', 'e', 3, 'c', 'o', 'm', 0, 0, 1, 0, 1};
                InetAddress host = InetAddress.getByName(address);
                try (DatagramSocket socket = new DatagramSocket()) {
                    socket.setSoTimeout(TIMEOUT);
                    socket.connect(host, port);
                    long start = System.nanoTime();
                    socket.send(new DatagramPacket(query, query.length));
                    socket.receive(new DatagramPacket(new byte[512], 512));
                    return (System.nanoTime() - start) / 1000000;
                }
            }
            String name = address;
            if (method >= ProviderPicker.DNS_QUERY_METHOD_HTTPS_IETF) {
                name = Uri.parse("https://" + address).getHost();
                port = 443;
            } else if (method == ProviderPicker.DNS_QUERY_METHOD_TLS && port == 53) {
                port = 853;
            }
            InetAddress host = InetAddress.getByName(name);
            try (Socket socket = new Socket()) {
                long start = System.nanoTime();
                socket.connect(new InetSocketAddress(host, port), TIMEOUT);
                return (System.nanoTime() - start) / 1000000;
            }
        } catch (Exception e) {
            return -1;
        }
    }
}
