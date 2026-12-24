package com.exory550.dns.provider;

import android.os.ParcelFileDescriptor;
import com.exory550.dns.service.DaedalusVpnService;
import com.exory550.dns.util.Logger;
import com.exory550.dns.server.AbstractDnsServer;
import org.pcap4j.packet.IpPacket;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLPeerUnverifiedException;
import javax.net.ssl.SSLSocket;
import java.io.DataOutputStream;
import java.net.DatagramPacket;
import java.net.Socket;

/**
 * Daedalus Project
 *
 * @author iTX Technologies
 * @link https://itxtech.org
 * <p>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
public class TlsProvider extends TcpProvider{
    public TlsProvider(ParcelFileDescriptor descriptor, DaedalusVpnService service) {
        super(descriptor, service);
    }

    @Override
    protected void forwardPacket(DatagramPacket outPacket, IpPacket parsedPacket, AbstractDnsServer dnsServer) {
        Socket dnsSocket;
        try {
            SSLContext context = SSLContext.getInstance("TLSv1.2");
            context.init(null, null, null);
            dnsSocket = context.getSocketFactory().createSocket(outPacket.getAddress(),
                    dnsServer.getPort() == 53 ? 853 : dnsServer.getPort());
            //Create TLS v1.2 socket
            //TODO: SNI

            service.protect(dnsSocket);

            // A plain SSLSocket checks the chain only, not who the certificate was issued to
            SSLSocket tls = (SSLSocket) dnsSocket;
            tls.setSoTimeout(5000);
            tls.startHandshake();
            if (!HttpsURLConnection.getDefaultHostnameVerifier()
                    .verify(outPacket.getAddress().getHostAddress(), tls.getSession())) {
                tls.close();
                throw new SSLPeerUnverifiedException("DoT certificate does not match "
                        + outPacket.getAddress().getHostAddress());
            }

            DataOutputStream dos = new DataOutputStream(dnsSocket.getOutputStream());
            byte[] packet = processUdpPacket(outPacket, parsedPacket);
            dos.writeShort(packet.length);
            dos.write(packet);
            dos.flush();

            if (parsedPacket != null) {
                dnsIn.add(new WaitingOnSocketPacket(dnsSocket, parsedPacket));
            } else {
                dnsSocket.close();
            }
        } catch (Exception e) {
            Logger.logException(e);
        }
    }
}
