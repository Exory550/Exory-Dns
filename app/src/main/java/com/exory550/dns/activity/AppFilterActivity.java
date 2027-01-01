package com.exory550.dns.activity;

import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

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
public class AppFilterActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.exory550.dns.util.Locales.wrap(base));
    }
    private RecyclerViewAdapter adapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        if (Daedalus.isDarkTheme()) {
            setTheme(R.style.AppTheme_Dark_NoActionBar);
        }
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_app_filter);
        Toolbar toolbar = findViewById(R.id.toolbar_filter);
        Drawable drawable = ContextCompat.getDrawable(this, R.drawable.ic_clear);
        RecyclerView recyclerView = findViewById(R.id.recyclerView_app_filter_list);
        LinearLayoutManager manager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(manager);
        Drawable wrappedDrawable = DrawableCompat.wrap(Objects.requireNonNull(drawable));
        DrawableCompat.setTint(wrappedDrawable, Color.WHITE);
        toolbar.setNavigationIcon(drawable);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());
        toolbar.setTitle(R.string.settings_app_filter);
        adapter = new RecyclerViewAdapter();
        recyclerView.setAdapter(adapter);
        new Thread(() -> adapter.updateList(getAppList())).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Daedalus.configurations.save();
    }

    @Override
    public void onResume() {
        super.onResume();
        adapter.notifyDataSetChanged();
    }

    private static class AppObject {
        private String appName;
        private String appPackageName;
        private Drawable appIcon;

        AppObject(String appName, String packageName, Drawable appIcon) {
            this.appName = appName;
            this.appPackageName = packageName;
            this.appIcon = appIcon;
        }
    }

    private ArrayList<AppObject> getAppList() {
        PackageManager packageManager = getBaseContext().getPackageManager();
        List<PackageInfo> packages = packageManager.getInstalledPackages(PackageManager.GET_PERMISSIONS);
        ArrayList<AppObject> appObjects = new ArrayList<>();
        for (PackageInfo pkg : packages) {
            appObjects.add(new AppObject(
                    pkg.applicationInfo.loadLabel(packageManager).toString(),
                    pkg.packageName,
                    pkg.applicationInfo.loadIcon(packageManager)
            ));
        }
        // Apps with an icon first, as those are the ones people look for; then by name
        HashSet<String> launchable = new HashSet<>();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo info : packageManager.queryIntentActivities(launcher, 0)) {
            launchable.add(info.activityInfo.packageName);
        }
        Collections.sort(appObjects, (first, second) -> {
            boolean firstShown = launchable.contains(first.appPackageName);
            if (firstShown != launchable.contains(second.appPackageName)) {
                return firstShown ? -1 : 1;
            }
            return first.appName.compareToIgnoreCase(second.appName);
        });
        return appObjects;
    }

    private class RecyclerViewAdapter extends RecyclerView.Adapter<RecyclerViewHolder> {
        private ArrayList<AppObject> appList = new ArrayList<>();

        void updateList(ArrayList<AppObject> appObjects) {
            runOnUiThread(() -> {
                appList = appObjects;
                notifyDataSetChanged();
            });
        }

        @NonNull
        @Override
        public RecyclerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.card_appview, parent, false);
            return new RecyclerViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerViewHolder holder, int position) {
            String packageName = appList.get(position).appPackageName;
            holder.appName.setText(appList.get(position).appName);
            holder.appIcon.setImageDrawable(appList.get(position).appIcon);
            // Rows are reused, so detach the old listener before changing the box
            holder.appCheck.setOnCheckedChangeListener(null);
            holder.appCheck.setChecked(Daedalus.configurations.getAppObjects().contains(packageName));
            holder.appCheck.setOnCheckedChangeListener((buttonView, isChecked) -> {
                ArrayList<String> selected = Daedalus.configurations.getAppObjects();
                if (!isChecked) {
                    selected.remove(packageName);
                } else if (!selected.contains(packageName)) {
                    selected.add(packageName);
                }
            });
        }

        @Override
        public int getItemCount() {
            return appList.size();
        }
    }

    private static class RecyclerViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {
        private ImageView appIcon;
        private TextView appName;
        private CheckBox appCheck;

        RecyclerViewHolder(@NonNull View itemView) {
            super(itemView);
            appIcon = itemView.findViewById(R.id.app_icon);
            appName = itemView.findViewById(R.id.app_name);
            appCheck = itemView.findViewById(R.id.app_check);
            itemView.setOnClickListener(this);
        }

        @Override
        public void onClick(View v) {
            appCheck.toggle();
        }
    }
}
