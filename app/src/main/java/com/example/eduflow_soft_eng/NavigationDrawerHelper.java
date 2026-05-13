package com.example.eduflow_soft_eng;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

public class NavigationDrawerHelper {

    public static void setup(AppCompatActivity activity, String username, String role) {
        DrawerLayout drawerLayout = activity.findViewById(R.id.drawerLayout);
        NavigationView navigationView = activity.findViewById(R.id.navigationView);
        ImageButton btnOpenDrawer = activity.findViewById(R.id.btnOpenDrawer);

        if (drawerLayout == null || navigationView == null) return;

        if (btnOpenDrawer != null) {
            btnOpenDrawer.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        }

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            Context ctx = activity;

            if (id == R.id.nav_home) {
                if (!(activity instanceof DashboardActivity)) {
                    Intent intent = new Intent(ctx, DashboardActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("ROLE", role);
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    ctx.startActivity(intent);
                }
            } else if (id == R.id.nav_academic) {
                if (!(activity instanceof ClassListActivity)) {
                    Intent intent = new Intent(ctx, ClassListActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("ROLE", role);
                    ctx.startActivity(intent);
                }
            } else if (id == R.id.nav_placement) {
                if (!(activity instanceof PlacementActivity)) {
                    Intent intent = new Intent(ctx, PlacementActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("ROLE", role);
                    ctx.startActivity(intent);
                }
            } else if (id == R.id.nav_resource) {
                if (!(activity instanceof ClassListActivity)) {
                    Intent intent = new Intent(ctx, ClassListActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("ROLE", role);
                    ctx.startActivity(intent);
                }
            } else if (id == R.id.nav_profile) {
                if (!(activity instanceof AnalyticsActivity)) {
                    Intent intent = new Intent(ctx, AnalyticsActivity.class);
                    intent.putExtra("USERNAME", username);
                    intent.putExtra("ROLE", role);
                    ctx.startActivity(intent);
                }
            } else if (id == R.id.nav_signout) {
                Intent intent = new Intent(ctx, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                ctx.startActivity(intent);
                activity.finishAffinity();
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }
}
