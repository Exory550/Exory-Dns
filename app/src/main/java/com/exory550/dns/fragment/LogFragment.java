package com.exory550.dns.fragment;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.RadioGroup;
import com.exory550.dns.util.LogFilter;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.snackbar.Snackbar;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.util.Logger;

import java.io.FileWriter;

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
public class LogFragment extends ToolbarFragment implements Toolbar.OnMenuItemClickListener {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_log, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ((RadioGroup) view.findViewById(R.id.group_log_filter))
                .setOnCheckedChangeListener((group, id) -> refresh());
        ((EditText) view.findViewById(R.id.editText_log_search)).addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                refresh();
            }
        });
        refresh();
    }

    private void refresh() {
        View view = getView();
        if (view == null) {
            return;
        }
        int checked = ((RadioGroup) view.findViewById(R.id.group_log_filter)).getCheckedRadioButtonId();
        int kind = checked == R.id.filter_blocked ? LogFilter.BLOCKED
                : checked == R.id.filter_error ? LogFilter.ERROR : LogFilter.ALL;
        String search = ((EditText) view.findViewById(R.id.editText_log_search)).getText().toString();
        String text = LogFilter.apply(Logger.getLog(), kind, search);
        if (text.isEmpty()) {
            text = getString(kind == LogFilter.BLOCKED ? R.string.log_empty_blocked : R.string.log_empty);
        }
        ((TextView) view.findViewById(R.id.textView_log)).setText(text);
    }

    private void export() {
        try {
            String file = Daedalus.logPath + System.currentTimeMillis() + ".log";
            FileWriter fileWriter = new FileWriter(file);
            fileWriter.write(Logger.getLog());
            fileWriter.close();
            Snackbar.make(getView(), getString(R.string.notice_export_complete) + file, Snackbar.LENGTH_SHORT)
                    .setAction("Action", null).show();
        } catch (Exception e) {
            Logger.logException(e);
        }
    }

    @Override
    public void checkStatus() {
        menu.findItem(R.id.nav_log).setChecked(true);
        toolbar.setTitle(R.string.action_log);
        toolbar.inflateMenu(R.menu.log);
        toolbar.setOnMenuItemClickListener(this);
    }

    @Override
    public boolean onMenuItemClick(MenuItem item) {
        int id = item.getItemId();

        switch (id) {
            case R.id.action_delete:
                Logger.init();
                refresh();
                break;
            case R.id.action_refresh:
                refresh();
                break;
            case R.id.action_export:
                export();
                break;
        }

        return true;
    }
}
