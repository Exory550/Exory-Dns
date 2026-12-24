package com.exory550.dns.fragment;

import android.graphics.Color;
import androidx.appcompat.graphics.drawable.DrawerArrowDrawable;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import android.os.Bundle;
import android.view.Menu;
import android.view.View;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import com.google.android.material.navigation.NavigationView;
import com.exory550.dns.R;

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
abstract public class ToolbarFragment extends Fragment {
    protected Toolbar toolbar;
    protected Menu menu;

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        menu = ((NavigationView) getActivity().findViewById(R.id.nav_view)).getMenu();
        toolbar = getActivity().findViewById(R.id.toolbar);
        toolbar.getMenu().clear();
        checkStatus();
        setUpNavigation();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        toolbar = null;
        menu = null;
    }

    /** A menu button on the home page, a back arrow everywhere else. */
    private void setUpNavigation() {
        boolean home = this instanceof HomeFragment;
        DrawerArrowDrawable icon = new DrawerArrowDrawable(toolbar.getContext());
        icon.setColor(Color.WHITE);
        icon.setProgress(home ? 0f : 1f);
        toolbar.setNavigationIcon(icon);
        toolbar.setNavigationContentDescription(home ? R.string.navigation_drawer_open : R.string.action_back);
        toolbar.setNavigationOnClickListener(v -> {
            if (home) {
                ((DrawerLayout) getActivity().findViewById(R.id.main_drawer_layout)).openDrawer(GravityCompat.START);
            } else {
                getActivity().onBackPressed();
            }
        });
    }

    public abstract void checkStatus();
}
