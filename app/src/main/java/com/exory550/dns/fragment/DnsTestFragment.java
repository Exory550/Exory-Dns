package com.exory550.dns.fragment;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.appcompat.widget.ListPopupWindow;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.server.AbstractDnsServer;
import com.exory550.dns.server.DnsServerHelper;
import com.exory550.dns.service.DaedalusVpnService;
import com.exory550.dns.util.Logger;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.minidns.dnsmessage.DnsMessage;
import org.minidns.dnsmessage.Question;
import org.minidns.record.Record;
import org.minidns.source.NetworkDataSource;

import java.io.IOException;
import java.net.IDN;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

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
public class DnsTestFragment extends ToolbarFragment {
    private static final Record.TYPE[] TYPES = {Record.TYPE.A, Record.TYPE.AAAA, Record.TYPE.CNAME,
            Record.TYPE.MX, Record.TYPE.TXT, Record.TYPE.NS, Record.TYPE.PTR, Record.TYPE.SOA, Record.TYPE.SRV};
    private static final String DOMAIN_PATTERN =
            "([A-Za-z0-9_]([A-Za-z0-9_-]{0,61}[A-Za-z0-9_])?\\.)+[A-Za-z][A-Za-z0-9-]*\\.?";

    private int serverIndex;
    private int typeIndex;
    /** Raised to make a running test stop reporting. */
    private volatile int run;

    private static class Result {
        String server;
        String domain;
        String text;
        long millis = -1;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dns_test, container, false);

        List<AbstractDnsServer> servers = DnsServerHelper.getAllServers();
        serverIndex = Math.max(0, Math.min(DnsServerHelper.getPosition(DnsServerHelper.getPrimary()), servers.size() - 1));
        List<String> serverNames = new ArrayList<>();
        for (AbstractDnsServer server : servers) {
            serverNames.add(server.getName());
        }
        List<String> typeNames = new ArrayList<>();
        for (Record.TYPE type : TYPES) {
            typeNames.add(type.name());
        }

        dropDown(view.findViewById(R.id.spinner_server_choice), R.string.test_label_server,
                serverNames, serverIndex, index -> serverIndex = index);
        dropDown(view.findViewById(R.id.spinner_type), R.string.test_label_type,
                typeNames, typeIndex, index -> typeIndex = index);

        AutoCompleteTextView domain = view.findViewById(R.id.autoCompleteTextView_test_url);
        domain.setAdapter(new ArrayAdapter<>(getActivity(), android.R.layout.simple_list_item_1,
                Daedalus.DEFAULT_TEST_DOMAINS));
        domain.setDropDownHeight(dp(192));

        Button start = view.findViewById(R.id.button_start_test);
        start.setOnClickListener(v -> startTest(view, servers.get(serverIndex)));

        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private interface Choice {
        void chosen(int index);
    }

    /** A field that opens a list at most five rows high, with the current row marked. */
    private void dropDown(TextView field, int label, List<String> items, int selected, Choice choice) {
        int[] current = {selected};
        showSelected(field, label, items.get(selected));
        field.setOnClickListener(v -> {
            ListPopupWindow popup = new ListPopupWindow(getActivity());
            popup.setAnchorView(field);
            popup.setModal(true);
            popup.setAdapter(new ArrayAdapter<>(getActivity(),
                    android.R.layout.simple_list_item_single_choice, items));
            popup.setHeight(items.size() > 5 ? dp(240) : ListPopupWindow.WRAP_CONTENT);
            popup.setOnItemClickListener((parent, row, position, id) -> {
                current[0] = position;
                showSelected(field, label, items.get(position));
                choice.chosen(position);
                popup.dismiss();
            });
            popup.show();
            ListView list = popup.getListView();
            list.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
            list.setItemChecked(current[0], true);
            list.setSelection(current[0]);
        });
    }

    private void showSelected(TextView field, int label, String value) {
        field.setText(value + "  \u25BE");
        field.setContentDescription(getString(label) + ": " + value);
    }

    private void startTest(View view, AbstractDnsServer chosen) {
        AutoCompleteTextView input = view.findViewById(R.id.autoCompleteTextView_test_url);
        String text = input.getText().toString().trim();
        String domain = text.isEmpty() ? Daedalus.DEFAULT_TEST_DOMAINS[0] : text;
        String ascii;
        try {
            ascii = IDN.toASCII(domain);
        } catch (IllegalArgumentException e) {
            ascii = "";
        }
        if (!ascii.matches(DOMAIN_PATTERN)) {
            input.setError(getString(R.string.test_bad_domain));
            return;
        }
        input.setError(null);
        ((InputMethodManager) Daedalus.getInstance().getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(view.getWindowToken(), 0);

        Button start = view.findViewById(R.id.button_start_test);
        View progress = view.findViewById(R.id.progress_test);
        LinearLayout results = view.findViewById(R.id.test_results);
        start.setEnabled(false);
        start.setText(R.string.test_testing);
        progress.setVisibility(View.VISIBLE);
        results.removeAllViews();

        Context context = getActivity();
        List<AbstractDnsServer> servers = new ArrayList<>();
        List<String> names = new ArrayList<>();
        servers.add(chosen);
        names.add(chosen.getName() + " (" + chosen.getRealName() + ")");
        addExtraServers(servers, names, context);

        Record.TYPE type = TYPES[typeIndex];
        String query = ascii;
        int current = ++run;
        new Thread(() -> {
            for (int i = 0; i < servers.size() && current == run; i++) {
                Result result = test(context, servers.get(i), query, type);
                result.server = names.get(i);
                result.domain = domain + "  \u00B7  " + type.name();
                view.post(() -> {
                    if (current == run) {
                        addCard(results, result);
                    }
                });
            }
            view.post(() -> {
                if (current == run) {
                    start.setEnabled(true);
                    start.setText(R.string.action_start_test);
                    progress.setVisibility(View.GONE);
                }
            });
        }).start();
    }

    /** The comma separated servers from the settings. */
    private void addExtraServers(List<AbstractDnsServer> servers, List<String> names, Context context) {
        boolean vpn = DaedalusVpnService.isActivated()
                && Daedalus.getPrefs().getBoolean("settings_advanced_switch", false);
        for (String entry : Daedalus.getPrefs().getString("dns_test_servers", "").split(",")) {
            String address = entry.trim();
            if (address.isEmpty()) {
                continue;
            }
            int port = AbstractDnsServer.DNS_SERVER_DEFAULT_PORT;
            // IPv4 is written address:port, IPv6 address|port
            String separator = address.contains(".") ? ":" : "\\|";
            String[] pieces = address.split(separator);
            if (pieces.length == 2) {
                try {
                    port = Integer.parseInt(pieces[1]);
                    address = pieces[0];
                } catch (NumberFormatException e) {
                    Logger.logException(e);
                }
            }
            String name = address;
            if (address.equals("10.0.0.2") || address.equals("10.0.0.3")) {
                // These only exist while the VPN is running
                if (!vpn) {
                    continue;
                }
                boolean primary = address.endsWith(".2");
                name = context.getString(primary ? R.string.test_via_primary : R.string.test_via_secondary,
                        DnsServerHelper.getDescription(primary ? DnsServerHelper.getPrimary()
                                : DnsServerHelper.getSecondary(), context));
            } else {
                for (AbstractDnsServer known : DnsServerHelper.getAllServers()) {
                    if (known.getAddress().equals(address)) {
                        name = known.getName();
                        break;
                    }
                }
            }
            servers.add(new AbstractDnsServer(address, port));
            names.add(name + " (" + address + ":" + port + ")");
        }
    }

    private Result test(Context context, AbstractDnsServer server, String domain, Record.TYPE type) {
        Result result = new Result();
        Logger.debug("Testing DNS server " + server.getRealName());
        try {
            DnsMessage message = DnsMessage.builder()
                    .addQuestion(new Question(domain, type))
                    .setId(new Random().nextInt(65536))
                    .setRecursionDesired(true)
                    .setOpcode(DnsMessage.OPCODE.QUERY)
                    .setResponseCode(DnsMessage.RESPONSE_CODE.NO_ERROR)
                    .setQrFlag(false)
                    .build();
            long start = System.currentTimeMillis();
            DnsMessage response = server.isHttpsServer() ? queryHttps(message, server.getAddress())
                    : new DnsQuery().queryDns(message, InetAddress.getByName(server.getAddress()), server.getPort());
            result.millis = System.currentTimeMillis() - start;

            StringBuilder answers = new StringBuilder();
            for (Record record : response.answerSection) {
                if (record.getPayload().getType() == type) {
                    answers.append(answers.length() == 0 ? "" : ", ").append(record.getPayload().toString());
                }
            }
            result.text = answers.length() == 0
                    ? context.getString(R.string.test_no_record, type.name()) : answers.toString();
        } catch (Exception e) {
            Logger.logException(e);
            result.millis = -1;
            result.text = context.getString(R.string.test_failed);
        }
        return result;
    }

    private DnsMessage queryHttps(DnsMessage message, String address) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder().callTimeout(5, TimeUnit.SECONDS).build();
        Request request = new Request.Builder()
                .url("https://" + address)
                .header("Accept", "application/dns-message")
                .post(RequestBody.create(MediaType.parse("application/dns-message"), message.toArray()))
                .build();
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("HTTP " + response.code());
            }
            return new DnsMessage(response.body().bytes());
        }
    }

    private void addCard(LinearLayout results, Result result) {
        if (getActivity() == null) {
            return;
        }
        boolean dark = Daedalus.isDarkTheme();
        View card = getActivity().getLayoutInflater().inflate(R.layout.card_test_result, results, false);
        card.setBackgroundResource(dark ? R.drawable.bg_card_dark : R.drawable.bg_card);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        ((TextView) card.findViewById(R.id.result_server)).setText(result.server);
        ((TextView) card.findViewById(R.id.result_domain)).setText(result.domain);
        ((TextView) card.findViewById(R.id.result_addresses)).setText(result.text);
        TextView latency = card.findViewById(R.id.result_latency);
        if (result.millis < 0) {
            latency.setVisibility(View.GONE);
            ((TextView) card.findViewById(R.id.result_addresses)).setTextColor(dark ? 0xFFF87171 : 0xFFDC2626);
        } else {
            latency.setText(getString(R.string.test_latency, result.millis));
            if (result.millis < 100) {
                latency.setTextColor(dark ? 0xFF4ADE80 : 0xFF15803D);
            } else if (result.millis <= 300) {
                latency.setTextColor(dark ? 0xFFFACC15 : 0xFFA16207);
            } else {
                latency.setTextColor(dark ? 0xFFF87171 : 0xFFDC2626);
            }
        }
        results.addView(card);
    }

    @Override
    public void checkStatus() {
        menu.findItem(R.id.nav_dns_test).setChecked(true);
        toolbar.setTitle(R.string.action_dns_test);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        run++;
    }

    private static class DnsQuery extends NetworkDataSource {
        DnsMessage queryDns(DnsMessage message, InetAddress address, int port) throws IOException {
            return queryUdp(message, address, port);
        }
    }
}
