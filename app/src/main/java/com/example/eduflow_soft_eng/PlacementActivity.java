package com.example.eduflow_soft_eng;

import android.content.Context;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Sprint-3: Placement Intelligence Activity.
 *
 * Features:
 *  1. Company Directory with CTC, eligibility, and rounds info
 *  2. Search/filter by company name or branch
 *  3. Tap a company → opens a BottomSheet with full details
 *  4. "Research Company" button → opens an in-app WebView browser
 *     that searches LinkedIn / Google for the company
 */
public class PlacementActivity extends AppCompatActivity {

    private RecyclerView recyclerCompanies;
    private CompanyAdapter adapter;
    private TextInputEditText etSearch;
    private ProgressBar progressBar;
    private MaterialToolbar toolbar;
    private DrawerLayout drawerLayout;
    private String username;
    private String role;

    // ── Sample seed data (replace with Firebase fetch in production) ────────
    private static final List<CompanyInfo> ALL_COMPANIES = Arrays.asList(
        new CompanyInfo("Google", "Software Engineering", "30–45 LPA",
            "8.0 CGPA | CS/IT/ECE",
            Arrays.asList("Online Aptitude", "DSA Technical Round", "System Design", "HR"),
            "https://careers.google.com", "Tech Giant"),

        new CompanyInfo("Microsoft", "SDE / Data Engineer", "25–40 LPA",
            "7.5 CGPA | CS/IT",
            Arrays.asList("Coding Round", "Technical Interview ×2", "HR Round"),
            "https://careers.microsoft.com", "Tech Giant"),

        new CompanyInfo("Amazon", "SDE-1 / SDE-2", "22–38 LPA",
            "7.0 CGPA | CS/IT/ECE",
            Arrays.asList("Online Test (DSA)", "Technical Interview ×3", "Bar Raiser", "HR"),
            "https://amazon.jobs", "Tech Giant"),

        new CompanyInfo("Infosys", "Systems Engineer", "3.6–5 LPA",
            "6.0 CGPA | All Branches",
            Arrays.asList("InfyTQ / Aptitude", "Technical Interview", "HR Round"),
            "https://infosys.com/careers", "IT Services"),

        new CompanyInfo("TCS", "Assistant Systems Engineer", "3.36–7 LPA",
            "6.0 CGPA | All Branches",
            Arrays.asList("TCS NQT", "Technical Round", "HR Round"),
            "https://nextstep.tcs.com", "IT Services"),

        new CompanyInfo("Wipro", "Project Engineer", "3.5–4.5 LPA",
            "6.0 CGPA | All Branches",
            Arrays.asList("Online Test", "Technical Interview", "HR Round"),
            "https://careers.wipro.com", "IT Services"),

        new CompanyInfo("Deloitte", "Analyst / Consultant", "6–10 LPA",
            "6.5 CGPA | CS/IT/ECE/Mech",
            Arrays.asList("Aptitude Test", "Group Discussion", "Technical Interview", "HR"),
            "https://deloitte.com/careers", "Consulting"),

        new CompanyInfo("Goldman Sachs", "New Analyst", "18–28 LPA",
            "7.5 CGPA | CS/IT/Maths",
            Arrays.asList("HackerRank Test", "Technical ×3", "Super Day HR"),
            "https://goldmansachs.com/careers", "Finance / Quant"),

        new CompanyInfo("Juspay", "SDE-1", "14–20 LPA",
            "7.0 CGPA | CS/IT",
            Arrays.asList("Coding Test (Haskell/Java)", "Technical ×2", "HR"),
            "https://juspay.in/careers", "Fintech"),

        new CompanyInfo("Zoho", "Software Engineer", "4–8 LPA",
            "6.0 CGPA | CS/IT/ECE",
            Arrays.asList("Written Test", "Technical ×2", "HR Round"),
            "https://zoho.com/careers", "SaaS / Product")
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_placement);

        username = getIntent().getStringExtra("USERNAME");
        role     = getIntent().getStringExtra("ROLE");
        if (role == null) role = "student";

        toolbar      = findViewById(R.id.toolbar);
        recyclerCompanies = findViewById(R.id.recyclerCompanies);
        etSearch     = findViewById(R.id.etSearch);
        progressBar  = findViewById(R.id.progressBar);
        drawerLayout = findViewById(R.id.drawerLayout);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> {
            if (drawerLayout != null) drawerLayout.openDrawer(GravityCompat.START);
            else finish();
        });

        NavigationDrawerHelper.setup(this, username, role);

        setupRecycler();
        setupSearch();
    }

    // ── RecyclerView ──────────────────────────────────────────────────────

    private void setupRecycler() {
        adapter = new CompanyAdapter(this, new ArrayList<>(ALL_COMPANIES),
                company -> showCompanyBottomSheet(company));
        recyclerCompanies.setLayoutManager(new LinearLayoutManager(this));
        recyclerCompanies.setAdapter(adapter);
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { filterCompanies(s.toString()); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void filterCompanies(String query) {
        if (query == null || query.trim().isEmpty()) {
            adapter.updateList(new ArrayList<>(ALL_COMPANIES));
            return;
        }
        String q = query.toLowerCase().trim();
        List<CompanyInfo> filtered = new ArrayList<>();
        for (CompanyInfo c : ALL_COMPANIES) {
            if (c.name.toLowerCase().contains(q)
                    || c.eligibility.toLowerCase().contains(q)
                    || c.sector.toLowerCase().contains(q)
                    || c.role.toLowerCase().contains(q)) {
                filtered.add(c);
            }
        }
        adapter.updateList(filtered);
    }

    // ── Company Bottom Sheet ──────────────────────────────────────────────

    private void showCompanyBottomSheet(CompanyInfo company) {
        BottomSheetDialog sheet = new BottomSheetDialog(this, R.style.Theme_EduFlow_Soft_Eng);
        View view = LayoutInflater.from(this).inflate(R.layout.sheet_company_detail, null);
        sheet.setContentView(view);

        // Populate views
        ((TextView) view.findViewById(R.id.tvCompanyName)).setText(company.name);
        ((TextView) view.findViewById(R.id.tvCompanyRole)).setText(company.role);
        ((TextView) view.findViewById(R.id.tvCTC)).setText("💰 " + company.ctc);
        ((TextView) view.findViewById(R.id.tvEligibility)).setText("🎓 " + company.eligibility);
        ((TextView) view.findViewById(R.id.tvSector)).setText("🏢 " + company.sector);

        // Interview rounds
        ChipGroup chipGroup = view.findViewById(R.id.chipGroupRounds);
        chipGroup.removeAllViews();
        for (int i = 0; i < company.rounds.size(); i++) {
            Chip chip = new Chip(this);
            chip.setText((i + 1) + ". " + company.rounds.get(i));
            chip.setChipBackgroundColorResource(R.color.brand_surface);
            chip.setTextColor(getColor(R.color.brand_text_primary));
            chip.setClickable(false);
            chipGroup.addView(chip);
        }

        // In-app browser button
        MaterialButton btnResearch = view.findViewById(R.id.btnResearchCompany);
        btnResearch.setOnClickListener(v -> {
            sheet.dismiss();
            openInAppBrowser(company);
        });

        MaterialButton btnLinkedIn = view.findViewById(R.id.btnLinkedIn);
        btnLinkedIn.setOnClickListener(v -> {
            sheet.dismiss();
            openWebViewActivity(
                "LinkedIn – " + company.name,
                "https://www.linkedin.com/search/results/companies/?keywords=" +
                        company.name.replace(" ", "%20"));
        });

        // Interview Questions button
        MaterialButton btnInterviewQuestions = view.findViewById(R.id.btnInterviewQuestions);
        btnInterviewQuestions.setOnClickListener(v -> {
            sheet.dismiss();
            searchInterviewQuestions(company);
        });

        sheet.show();
    }

    // ── In-app browser ────────────────────────────────────────────────────

    private void openInAppBrowser(CompanyInfo company) {
        // Build a Google search URL for the company's placement/interview info
        String searchQuery = company.name + " placement drive interview questions CTC";
        String url = "https://www.google.com/search?q=" + searchQuery.replace(" ", "+");
        openWebViewActivity("🔍 " + company.name, url);
    }

    private void openWebViewActivity(String title, String url) {
        android.content.Intent intent = new android.content.Intent(this, WebViewActivity.class);
        intent.putExtra("TITLE", title);
        intent.putExtra("URL", url);
        startActivity(intent);
    }

    private void searchInterviewQuestions(CompanyInfo company) {
        // Build a comprehensive search query for interview questions
        String searchQuery = company.name + " interview questions technical " + 
                          company.role + " experience " + 
                          company.sector.toLowerCase() + " placement";
        
        // Use multiple sources for better results
        String url = "https://www.google.com/search?q=" + searchQuery.replace(" ", "+") + 
                   "&tbm=isch"; // Include image search for visual content
        
        openWebViewActivity("📝 " + company.name + " Interview Questions", url);
    }

    // ── Inner data model ─────────────────────────────────────────────────

    public static class CompanyInfo {
        public final String name;
        public final String role;
        public final String ctc;
        public final String eligibility;
        public final List<String> rounds;
        public final String website;
        public final String sector;

        public CompanyInfo(String name, String role, String ctc, String eligibility,
                           List<String> rounds, String website, String sector) {
            this.name = name;
            this.role = role;
            this.ctc = ctc;
            this.eligibility = eligibility;
            this.rounds = rounds;
            this.website = website;
            this.sector = sector;
        }
    }

    // ── RecyclerView Adapter ──────────────────────────────────────────────

    public static class CompanyAdapter extends RecyclerView.Adapter<CompanyAdapter.VH> {

        private final Context context;
        private List<CompanyInfo> companies;
        private final OnCompanyClick listener;

        public interface OnCompanyClick { void onClick(CompanyInfo c); }

        public CompanyAdapter(Context ctx, List<CompanyInfo> companies, OnCompanyClick l) {
            this.context = ctx;
            this.companies = companies;
            this.listener = l;
        }

        public void updateList(List<CompanyInfo> list) {
            this.companies = list;
            notifyDataSetChanged();
        }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(context).inflate(R.layout.item_company, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            CompanyInfo c = companies.get(position);
            h.tvName.setText(c.name);
            h.tvRole.setText(c.role);
            h.tvCTC.setText(c.ctc);
            h.tvSector.setText(c.sector);
            h.tvEligibility.setText(c.eligibility);
            h.itemView.setOnClickListener(v -> listener.onClick(c));
        }

        @Override public int getItemCount() { return companies.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvRole, tvCTC, tvSector, tvEligibility;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvCompanyName);
                tvRole = v.findViewById(R.id.tvRole);
                tvCTC  = v.findViewById(R.id.tvCTC);
                tvSector = v.findViewById(R.id.tvSector);
                tvEligibility = v.findViewById(R.id.tvEligibility);
            }
        }
    }
}
