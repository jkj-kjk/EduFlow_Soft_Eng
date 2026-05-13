package com.example.eduflow_soft_eng;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class ClassDetailActivity extends AppCompatActivity {

    private MaterialToolbar toolbar;
    private TabLayout tabLayout;
    private ViewPager2 viewPager;

    private String classId;
    private String className;
    private String username;
    private String role;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_class_detail);

        classId = getIntent().getStringExtra("CLASS_ID");
        className = getIntent().getStringExtra("CLASS_NAME");
        username = getIntent().getStringExtra("USERNAME");
        role = getIntent().getStringExtra("ROLE");

        toolbar = findViewById(R.id.toolbar);
        tabLayout = findViewById(R.id.tabLayout);
        viewPager = findViewById(R.id.viewPager);

        setSupportActionBar(toolbar);
        toolbar.setTitle(className != null ? className : "Class Detail");
        toolbar.setNavigationOnClickListener(v -> {
            DrawerLayout drawer = findViewById(R.id.drawerLayout);
            if (drawer != null) drawer.openDrawer(GravityCompat.START);
            else finish();
        });
        NavigationDrawerHelper.setup(this, username, role);

        viewPager.setAdapter(new ClassPagerAdapter(this));
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            switch (position) {
                case 0: tab.setText("Stream"); break;
                case 1: tab.setText("Assignments"); break;
                case 2: tab.setText("Resources"); break;
                case 3: tab.setText("Students"); break;
            }
        }).attach();
    }

    private class ClassPagerAdapter extends FragmentStateAdapter {
        public ClassPagerAdapter(@NonNull FragmentActivity fa) { super(fa); }

        @NonNull @Override
        public Fragment createFragment(int position) {
            switch (position) {
                case 0: return StreamFragment.newInstance(classId, username, role);
                case 1: return AssignmentsFragment.newInstance(classId, username, role);
                case 2: return ResourcesFragment.newInstance(classId, username, role);
                case 3: return StudentsFragment.newInstance(classId, username, role);
                default: return StreamFragment.newInstance(classId, username, role);
            }
        }

        @Override public int getItemCount() { return 4; }
    }

    public String getClassId() { return classId; }
    public String getUsername() { return username; }
    public String getRole() { return role; }
}
