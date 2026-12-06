// extensions/netflix/src/main/java/app/zaxor/extension/netflix/HiddenCategoriesActivity.java
package app.zaxor.extension.netflix;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Searchable Netflix hidden genre browser reading {@code assets/netflix_hidden_genres.tsv}.
 * Ported & upgraded from semicoloncolonel/mobile-morphe-patches (GPL-3.0).
 */
@SuppressWarnings("unused")
public final class HiddenCategoriesActivity extends Activity {

    private static final String ASSET = "netflix_hidden_genres.tsv";
    private static final String GENRE_URL = "https://www.netflix.com/browse/genre/";
    private static final int BG_DARK = 0xFF141414;
    private static final int BG_CARD = 0xFF1E1E1E;
    private static final int ACCENT_RED = 0xFFE50914;

    private static final class Category {
        final String id;
        final String name;
        final String folded;

        Category(String id, String name) {
            this.id = id;
            this.name = name;
            this.folded = NetflixI18n.fold(name + " " + id);
        }

        @Override
        public String toString() {
            return name + "  [" + id + "]";
        }
    }

    private final List<Category> all = new ArrayList<>();
    private final List<Category> shown = new ArrayList<>();
    private ArrayAdapter<Category> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        NetflixSettings.init(this);
        loadGenres();

        int pad = Math.round(14 * getResources().getDisplayMetrics().density);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(NetflixI18n.t("Thể loại ẩn (" + all.size() + ")", "Hidden Categories (" + all.size() + ")"));
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(title);

        Button surpriseBtn = new Button(this);
        surpriseBtn.setText(NetflixI18n.t("Ngẫu nhiên", "Surprise Me"));
        surpriseBtn.setAllCaps(false);
        surpriseBtn.setTextColor(0xFFFFFFFF);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT_RED);
        bg.setCornerRadius(pad * 0.5f);
        surpriseBtn.setBackground(bg);
        surpriseBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!all.isEmpty()) {
                    openGenre(all.get(new Random().nextInt(all.size())).id);
                }
            }
        });
        header.addView(surpriseBtn);
        root.addView(header);

        EditText search = new EditText(this);
        search.setHint(NetflixI18n.t("Tìm kiếm trong " + all.size() + " thể loại...", "Search " + all.size() + " categories..."));
        search.setHintTextColor(0xFFB3B3B3);
        search.setTextColor(0xFFFFFFFF);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(BG_CARD);
        sbg.setCornerRadius(pad * 0.6f);
        search.setBackground(sbg);
        search.setPadding(pad, pad / 2, pad, pad / 2);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = pad / 2;
        slp.bottomMargin = pad / 2;
        search.setLayoutParams(slp);
        root.addView(search);

        ListView list = new ListView(this);
        list.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        adapter = new ArrayAdapter<Category>(this, android.R.layout.simple_list_item_1, shown) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) super.getView(position, convertView, parent);
                tv.setTextColor(0xFFFFFFFF);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                return tv;
            }
        };
        list.setAdapter(adapter);
        root.addView(list);
        setContentView(root);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                openGenre(shown.get(position).id);
            }
        });
    }

    private void loadGenres() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(getAssets().open(ASSET), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab > 0 && tab < line.length() - 1) {
                    all.add(new Category(line.substring(0, tab), line.substring(tab + 1)));
                }
            }
            shown.addAll(all);
        } catch (Throwable t) {
            NetflixLogger.error("Could not load hidden genres asset", t);
            Toast.makeText(this, "Could not load hidden genres.", Toast.LENGTH_SHORT).show();
        }
    }

    private void filter(String query) {
        String q = NetflixI18n.fold(query.trim());
        shown.clear();
        if (q.isEmpty()) {
            shown.addAll(all);
        } else {
            for (Category c : all) {
                if (c.folded.contains(q)) {
                    shown.add(c);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void openGenre(String genreId) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(GENRE_URL + genreId));
        intent.setPackage(getPackageName());
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(intent);
        } catch (Throwable t) {
            intent.setPackage("com.netflix.mediaclient");
            startActivity(intent);
        }
    }
}
