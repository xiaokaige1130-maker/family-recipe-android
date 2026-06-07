package com.family.recipe;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class MainActivity extends Activity {
    private static final int ORANGE = Color.rgb(255, 104, 67);
    private static final int RED = Color.rgb(235, 63, 61);
    private static final int BG = Color.rgb(250, 250, 248);
    private static final int PICK_DISH_IMAGE = 1001;
    private static final int PICK_MEAL_PHOTO = 1002;

    private final Random random = new Random();
    private final List<Dish> dishes = new ArrayList<>();
    private final List<SavedMenu> savedMenus = new ArrayList<>();
    private final Map<String, Integer> table = new LinkedHashMap<>();
    private final List<TextView> categoryViews = new ArrayList<>();
    private final List<Button> modeButtons = new ArrayList<>();

    private FrameLayout appRoot;
    private FrameLayout mealSlot;
    private LinearLayout dishList;
    private LinearLayout categoryList;
    private ScrollView dishScroll;
    private TextView tableTitle;
    private TextView tableHint;
    private Button doneButton;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private String mode = "在家吃";
    private String category = "全部";
    private String mealPhotoUri = "";
    private Dish pendingRandom;
    private Dish pendingImageDish;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadState();
        setContentView(buildUi());
        renderAll();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (Exception ignored) {
        }
        if (requestCode == PICK_DISH_IMAGE && pendingImageDish != null) {
            pendingImageDish.imageUri = uri.toString();
            saveState();
            renderDishes();
            Toast.makeText(this, "菜品图片已更新", Toast.LENGTH_SHORT).show();
        } else if (requestCode == PICK_MEAL_PHOTO) {
            mealPhotoUri = uri.toString();
            saveState();
            renderMealSlot();
            Toast.makeText(this, "今天这桌饭已存起来", Toast.LENGTH_SHORT).show();
        }
    }

    private View buildUi() {
        appRoot = new FrameLayout(this);
        appRoot.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        appRoot.addView(page, match());
        page.addView(topBar(), new LinearLayout.LayoutParams(-1, dp(82)));

        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setGravity(Gravity.CENTER_VERTICAL);
        modeRow.setPadding(dp(14), dp(8), dp(14), dp(8));
        page.addView(modeRow, new LinearLayout.LayoutParams(-1, dp(58)));
        modeRow.addView(modeButton("在家吃"), new LinearLayout.LayoutParams(0, dp(42), 1));
        modeRow.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
        modeRow.addView(modeButton("下馆子"), new LinearLayout.LayoutParams(0, dp(42), 1));

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.HORIZONTAL);
        page.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));

        ScrollView leftScroll = new ScrollView(this);
        leftScroll.setVerticalScrollBarEnabled(false);
        leftScroll.setBackgroundColor(Color.rgb(246, 246, 244));
        categoryList = new LinearLayout(this);
        categoryList.setOrientation(LinearLayout.VERTICAL);
        leftScroll.addView(categoryList);
        body.addView(leftScroll, new LinearLayout.LayoutParams(dp(94), -1));

        dishScroll = new ScrollView(this);
        dishScroll.setVerticalScrollBarEnabled(false);
        dishScroll.setClipToPadding(false);
        dishScroll.setPadding(dp(12), dp(10), dp(12), dp(92));
        dishList = new LinearLayout(this);
        dishList.setOrientation(LinearLayout.VERTICAL);
        dishScroll.addView(dishList);
        body.addView(dishScroll, new LinearLayout.LayoutParams(0, -1, 1));

        page.addView(tableBar(), new LinearLayout.LayoutParams(-1, dp(74)));

        return appRoot;
    }

    private View topBar() {
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(14), dp(16), dp(8));
        top.setBackgroundColor(Color.WHITE);

        mealSlot = new FrameLayout(this);
        mealSlot.setOnClickListener(v -> pickMealPhoto());
        top.addView(mealSlot, new LinearLayout.LayoutParams(dp(84), dp(48)));

        TextView random = headerButton("随机");
        random.setOnClickListener(v -> showGacha());
        LinearLayout.LayoutParams randomLp = new LinearLayout.LayoutParams(dp(54), dp(54));
        randomLp.setMargins(dp(8), 0, 0, 0);
        top.addView(random, randomLp);

        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setGravity(Gravity.CENTER);
        TextView title = text("家庭食堂 - 点菜", 22, Color.rgb(31, 31, 31), true);
        title.setGravity(Gravity.CENTER);
        TextView sub = text("家庭私厨", 13, Color.rgb(116, 116, 116), false);
        sub.setGravity(Gravity.CENTER);
        titleBox.addView(title);
        titleBox.addView(sub);
        top.addView(titleBox, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        TextView saved = headerButton("已点");
        saved.setOnClickListener(v -> showSavedMenusDialog());
        actions.addView(saved, new LinearLayout.LayoutParams(dp(54), dp(54)));
        TextView settings = headerButton("设置");
        settings.setOnClickListener(v -> showManageDialog());
        LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(dp(54), dp(54));
        settingsLp.setMargins(dp(6), 0, 0, 0);
        actions.addView(settings, settingsLp);
        top.addView(actions, new LinearLayout.LayoutParams(dp(116), dp(56)));
        return top;
    }

    private TextView headerButton(String label) {
        TextView button = text(label, 15, Color.WHITE, true);
        button.setGravity(Gravity.CENTER);
        button.setBackground(roundGradient(56, ORANGE, RED));
        return button;
    }

    private void renderMealSlot() {
        mealSlot.removeAllViews();
        if (!mealPhotoUri.isEmpty()) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setImageURI(Uri.parse(mealPhotoUri));
            img.setBackground(round(Color.rgb(255, 244, 225), 18));
            mealSlot.addView(img, new FrameLayout.LayoutParams(-1, -1));
        } else {
            TextView label = text("饭照", 18, Color.rgb(255, 126, 83), true);
            label.setGravity(Gravity.CENTER);
            label.setBackground(round(Color.rgb(255, 244, 225), 18));
            mealSlot.addView(label, new FrameLayout.LayoutParams(-1, -1));
        }
    }

    private Button modeButton(String value) {
        Button button = new Button(this);
        button.setText(value);
        button.setAllCaps(false);
        button.setTextSize(15);
        button.setOnClickListener(v -> {
            mode = value;
            category = "全部";
            table.clear();
            renderAll();
        });
        modeButtons.add(button);
        return button;
    }

    private View tableBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(16), dp(8), dp(16), dp(8));
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(dp(10));
        bar.setOnClickListener(v -> showTableDialog());

        bar.addView(new DishImageView(this, null, Color.rgb(255, 189, 117), Color.rgb(255, 243, 222), "餐"), new LinearLayout.LayoutParams(dp(50), dp(50)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(10), 0, 0, 0);
        tableTitle = text("餐桌空空", 18, Color.rgb(45, 42, 38), true);
        tableHint = text("点开餐桌可删除点错的菜", 12, Color.rgb(138, 132, 124), false);
        copy.addView(tableTitle);
        copy.addView(tableHint);
        bar.addView(copy, new LinearLayout.LayoutParams(0, -1, 1));

        doneButton = new Button(this);
        doneButton.setAllCaps(false);
        doneButton.setText("选好了");
        doneButton.setTextSize(16);
        doneButton.setTextColor(Color.WHITE);
        doneButton.setOnClickListener(v -> saveCurrentMenu());
        bar.addView(doneButton, new LinearLayout.LayoutParams(dp(112), dp(50)));
        return bar;
    }

    private void renderAll() {
        renderMealSlot();
        renderModeButtons();
        renderCategories();
        renderDishes();
        renderTable();
    }

    private void renderModeButtons() {
        for (Button button : modeButtons) {
            boolean active = button.getText().toString().equals(mode);
            button.setBackground(active ? roundGradient(14, ORANGE, RED) : round(Color.WHITE, 14));
            button.setTextColor(active ? Color.WHITE : Color.rgb(83, 80, 76));
        }
    }

    private void renderCategories() {
        categoryList.removeAllViews();
        categoryViews.clear();
        for (String name : categoriesForMode()) {
            TextView item = text(name, 18, Color.rgb(134, 132, 128), false);
            item.setGravity(Gravity.CENTER);
            item.setOnClickListener(v -> {
                category = name;
                renderCategories();
                renderDishes();
            });
            categoryViews.add(item);
            categoryList.addView(item, new LinearLayout.LayoutParams(-1, dp(76)));
        }
        for (TextView item : categoryViews) {
            boolean active = item.getText().toString().equals(category);
            item.setTextColor(active ? Color.WHITE : Color.rgb(134, 132, 128));
            item.setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            item.setBackground(active ? roundGradient(14, ORANGE, RED) : null);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) item.getLayoutParams();
            lp.setMargins(dp(8), dp(8), dp(8), dp(8));
            item.setLayoutParams(lp);
        }
    }

    private void renderDishes() {
        dishList.removeAllViews();
        List<Dish> visible = filteredDishes();
        if (visible.isEmpty()) {
            TextView empty = text("这个分类还没有菜，点右上角设置添加。", 16, Color.rgb(126, 120, 112), false);
            empty.setGravity(Gravity.CENTER);
            dishList.addView(empty, new LinearLayout.LayoutParams(-1, dp(160)));
        }
        for (Dish dish : visible) {
            dishList.addView(dishCard(dish));
        }
        dishScroll.post(() -> dishScroll.scrollTo(0, 0));
    }

    private View dishCard(Dish dish) {
        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackground(round(Color.WHITE, 18));
        card.setElevation(dp(3));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(-1, dp(122));
        cardLp.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(cardLp);
        card.setOnLongClickListener(v -> {
            showDishEditor(dish);
            return true;
        });

        card.addView(dishImage(dish, dp(92), dp(92)));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), 0, dp(8), 0);
        info.addView(text(dish.name, 18, Color.rgb(24, 24, 24), true));
        info.addView(text(dish.subtitle, 14, Color.rgb(147, 143, 137), false));
        info.addView(tagRow(dish.tags));
        card.addView(info, new LinearLayout.LayoutParams(0, -1, 1));

        TextView add = text("+", 30, Color.WHITE, false);
        add.setGravity(Gravity.CENTER);
        add.setBackground(roundGradient(54, ORANGE, RED));
        add.setOnClickListener(v -> addDish(dish));
        card.addView(add, new LinearLayout.LayoutParams(dp(54), dp(54)));
        return card;
    }

    private View dishImage(Dish dish, int w, int h) {
        return dishImageView(dish, w, h, true);
    }

    private View dishImageView(Dish dish, int w, int h, boolean editable) {
        if (dish.imageUri != null && !dish.imageUri.isEmpty()) {
            ImageView img = new ImageView(this);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            img.setImageURI(Uri.parse(dish.imageUri));
            img.setBackground(round(dish.bgColor, 12));
            img.setClipToOutline(false);
            if (editable) {
                img.setOnClickListener(v -> pickDishImage(dish));
            }
            img.setLayoutParams(new LinearLayout.LayoutParams(w, h));
            return img;
        }
        DishImageView fallback = new DishImageView(this, dish.imageUri, dish.color, dish.bgColor, dish.shortName);
        if (editable) {
            fallback.setOnClickListener(v -> pickDishImage(dish));
        }
        fallback.setLayoutParams(new LinearLayout.LayoutParams(w, h));
        return fallback;
    }

    private View tagRow(List<String> tags) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, 0);
        scroll.addView(row);
        for (String tag : tags) {
            TextView label = text(tag, 12, Color.rgb(186, 126, 76), false);
            label.setGravity(Gravity.CENTER);
            label.setBackground(round(Color.rgb(255, 247, 235), 6));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(24));
            lp.setMargins(0, 0, dp(6), 0);
            row.addView(label, lp);
        }
        return scroll;
    }

    private void addDish(Dish dish) {
        Integer count = table.get(dish.id);
        table.put(dish.id, count == null ? 1 : count + 1);
        renderTable();
    }

    private void renderTable() {
        int count = tableCount();
        if (count == 0) {
            tableTitle.setText("餐桌空空");
            tableHint.setText("点开餐桌可删除点错的菜");
            doneButton.setBackground(round(Color.rgb(205, 205, 205), 24));
        } else {
            tableTitle.setText("餐桌已有 " + count + " 道");
            tableHint.setText("点开查看，选好了会存入菜单");
            doneButton.setBackground(roundGradient(24, ORANGE, RED));
        }
    }

    private int tableCount() {
        int count = 0;
        for (Integer value : table.values()) {
            count += value;
        }
        return count;
    }

    private void showTableDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(8), dp(8), dp(8));
        if (table.isEmpty()) {
            box.addView(text("餐桌还是空的，先点几个菜。", 16, Color.rgb(80, 76, 70), false));
        } else {
            for (String id : new ArrayList<>(table.keySet())) {
                Dish dish = findDish(id);
                if (dish == null) {
                    continue;
                }
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(6), 0, dp(6));
                row.addView(text(dish.name + " x" + table.get(id), 16, Color.rgb(32, 31, 29), true), new LinearLayout.LayoutParams(0, -2, 1));
                Button minus = miniButton("-1");
                minus.setOnClickListener(v -> {
                    int next = table.get(id) - 1;
                    if (next <= 0) {
                        table.remove(id);
                    } else {
                        table.put(id, next);
                    }
                    renderTable();
                    Toast.makeText(this, "餐桌已更新", Toast.LENGTH_SHORT).show();
                });
                row.addView(minus, new LinearLayout.LayoutParams(dp(62), dp(40)));
                Button remove = miniButton("删除");
                remove.setOnClickListener(v -> {
                    table.remove(id);
                    renderTable();
                    Toast.makeText(this, "已从餐桌删除", Toast.LENGTH_SHORT).show();
                });
                row.addView(remove, new LinearLayout.LayoutParams(dp(72), dp(40)));
                box.addView(row);
            }
        }
        new AlertDialog.Builder(this)
                .setTitle("已点的菜")
                .setView(box)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void saveCurrentMenu() {
        if (table.isEmpty()) {
            Toast.makeText(this, "餐桌还是空的，先点菜或按随机。", Toast.LENGTH_SHORT).show();
            return;
        }
        SavedMenu saved = new SavedMenu("menu_" + System.currentTimeMillis(), "家庭私厨菜单 " + (savedMenus.size() + 1), System.currentTimeMillis(), new LinkedHashMap<>(table));
        savedMenus.add(0, saved);
        table.clear();
        saveState();
        renderTable();
        Toast.makeText(this, "菜单已保存，可在右上角“已点”里分享。", Toast.LENGTH_LONG).show();
    }

    private String menuShareText(SavedMenu menu) {
        StringBuilder sb = new StringBuilder("今天家庭私厨菜单：\n");
        for (String id : menu.items.keySet()) {
            Dish dish = findDish(id);
            if (dish != null) {
                sb.append("- ").append(dish.name).append(" x").append(menu.items.get(id)).append('\n');
            }
        }
        sb.append("\n来自三口饭局");
        return sb.toString();
    }

    private void shareSavedMenu(SavedMenu menu) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, menuShareText(menu));
        startActivity(Intent.createChooser(intent, "分享已存菜单"));
    }

    private void showGacha() {
        List<Dish> pool = filteredDishes();
        if (pool.isEmpty()) {
            pool = modeDishes();
        }
        if (pool.isEmpty()) {
            Toast.makeText(this, "先在设置里添加菜品。", Toast.LENGTH_SHORT).show();
            return;
        }
        final List<Dish> rollPool = pool;
        final FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(Color.argb(215, 255, 255, 255));
        appRoot.addView(overlay, match());

        GachaMachineView machine = new GachaMachineView(this);
        FrameLayout.LayoutParams machineLp = new FrameLayout.LayoutParams(dp(330), dp(430), Gravity.CENTER);
        machineLp.setMargins(0, 0, 0, dp(70));
        overlay.addView(machine, machineLp);

        TextView close = text("×", 24, Color.rgb(92, 92, 92), false);
        close.setGravity(Gravity.CENTER);
        close.setBackground(round(Color.rgb(224, 224, 224), 36));
        final Runnable[] rollerRef = new Runnable[1];
        close.setOnClickListener(v -> {
            if (rollerRef[0] != null) {
                handler.removeCallbacks(rollerRef[0]);
            }
            appRoot.removeView(overlay);
        });
        FrameLayout.LayoutParams closeLp = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        closeLp.setMargins(0, 0, dp(38), dp(280));
        overlay.addView(close, closeLp);

        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        result.setGravity(Gravity.CENTER);
        result.setPadding(dp(12), dp(10), dp(12), dp(10));
        result.setBackground(round(Color.WHITE, 18));
        result.setElevation(dp(8));
        FrameLayout imageSlot = new FrameLayout(this);
        result.addView(imageSlot, new LinearLayout.LayoutParams(dp(130), dp(116)));
        Dish firstRoll = rollPool.get(random.nextInt(rollPool.size()));
        imageSlot.addView(dishImageView(firstRoll, dp(130), dp(116), false));
        TextView picked = text(firstRoll.name, 19, Color.rgb(31, 31, 31), true);
        picked.setGravity(Gravity.CENTER);
        result.addView(picked);
        FrameLayout.LayoutParams resultLp = new FrameLayout.LayoutParams(dp(210), dp(206), Gravity.CENTER);
        resultLp.setMargins(0, 0, 0, dp(70));
        overlay.addView(result, resultLp);

        Button join = new Button(this);
        join.setText("加入餐桌");
        join.setTextSize(20);
        join.setAllCaps(false);
        join.setTextColor(Color.WHITE);
        join.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        join.setBackground(roundGradient(26, ORANGE, RED));
        join.setEnabled(false);
        join.setAlpha(0.55f);
        join.setOnClickListener(v -> {
            addDish(pendingRandom);
            if (rollerRef[0] != null) {
                handler.removeCallbacks(rollerRef[0]);
            }
            appRoot.removeView(overlay);
        });
        FrameLayout.LayoutParams joinLp = new FrameLayout.LayoutParams(dp(250), dp(64), Gravity.CENTER | Gravity.BOTTOM);
        joinLp.setMargins(0, 0, 0, dp(92));
        overlay.addView(join, joinLp);

        final int[] tick = {0};
        Runnable roller = new Runnable() {
            @Override
            public void run() {
                Dish dish = rollPool.get(random.nextInt(rollPool.size()));
                imageSlot.removeAllViews();
                imageSlot.addView(dishImageView(dish, dp(130), dp(116), false));
                picked.setText(dish.name);
                tick[0]++;
                if (tick[0] < 14) {
                    handler.postDelayed(this, 90);
                } else {
                    pendingRandom = dish;
                    picked.setText(dish.name);
                    join.setEnabled(true);
                    join.setAlpha(1f);
                    join.setText("加入餐桌");
                }
            }
        };
        rollerRef[0] = roller;
        handler.postDelayed(roller, 60);
    }

    private void showManageDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(4), dp(4), dp(4), dp(4));
        Button add = miniButton("+ 新增菜品");
        add.setOnClickListener(v -> showDishEditor(null));
        box.addView(add, new LinearLayout.LayoutParams(-1, dp(46)));
        for (Dish dish : dishes) {
            if (!dish.mode.equals(mode)) {
                continue;
            }
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(5), 0, dp(5));
            row.addView(text(dish.name + " · " + dish.category, 14, Color.rgb(38, 36, 33), false), new LinearLayout.LayoutParams(0, -2, 1));
            Button image = miniButton("图片");
            image.setOnClickListener(v -> pickDishImage(dish));
            row.addView(image, new LinearLayout.LayoutParams(dp(64), dp(38)));
            Button edit = miniButton("编辑");
            edit.setOnClickListener(v -> showDishEditor(dish));
            row.addView(edit, new LinearLayout.LayoutParams(dp(64), dp(38)));
            Button del = miniButton("删");
            del.setOnClickListener(v -> {
                dishes.remove(dish);
                table.remove(dish.id);
                saveState();
                renderAll();
                Toast.makeText(this, "菜品已删除", Toast.LENGTH_SHORT).show();
            });
            row.addView(del, new LinearLayout.LayoutParams(dp(48), dp(38)));
            box.addView(row);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this)
                .setTitle(mode + " · 菜单维护")
                .setView(scroll)
                .setPositiveButton("完成", null)
                .show();
    }

    private void showSavedMenusDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(6), dp(6), dp(6), dp(6));
        if (savedMenus.isEmpty()) {
            box.addView(text("还没有保存过菜单。先点几个菜，再按“选好了”。", 15, Color.rgb(80, 76, 70), false));
        } else {
            for (SavedMenu menu : new ArrayList<>(savedMenus)) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(6), 0, dp(6));
                row.addView(text(menu.title + " · " + savedMenuSummary(menu), 14, Color.rgb(38, 36, 33), false), new LinearLayout.LayoutParams(0, -2, 1));
                Button view = miniButton("查看");
                view.setOnClickListener(v -> showSavedMenuDetail(menu));
                row.addView(view, new LinearLayout.LayoutParams(dp(72), dp(40)));
                Button share = miniButton("分享");
                share.setOnClickListener(v -> shareSavedMenu(menu));
                row.addView(share, new LinearLayout.LayoutParams(dp(72), dp(40)));
                Button delete = miniButton("删除");
                delete.setOnClickListener(v -> {
                    savedMenus.remove(menu);
                    saveState();
                    Toast.makeText(this, "已点菜单已删除", Toast.LENGTH_SHORT).show();
                    showSavedMenusDialog();
                });
                row.addView(delete, new LinearLayout.LayoutParams(dp(72), dp(40)));
                box.addView(row);
            }
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this)
                .setTitle("已点菜单")
                .setView(scroll)
                .setPositiveButton("关闭", null)
                .show();
    }

    private void showSavedMenuDetail(SavedMenu menu) {
        final AlertDialog[] dialogRef = new AlertDialog[1];
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(6), dp(6), dp(6), dp(6));

        Button add = miniButton("+ 添加菜");
        add.setOnClickListener(v -> showAddDishToSavedMenu(menu, dialogRef[0]));
        box.addView(add, new LinearLayout.LayoutParams(-1, dp(46)));

        if (menu.items.isEmpty()) {
            TextView empty = text("这个菜单还没有菜，点上面添加。", 15, Color.rgb(80, 76, 70), false);
            empty.setPadding(0, dp(12), 0, dp(12));
            box.addView(empty);
        } else {
            for (String id : new ArrayList<>(menu.items.keySet())) {
                Dish dish = findDish(id);
                if (dish == null) {
                    continue;
                }
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(6), 0, dp(6));
                row.addView(text(dish.name + " x" + menu.items.get(id), 15, Color.rgb(38, 36, 33), true), new LinearLayout.LayoutParams(0, -2, 1));

                Button plus = miniButton("+1");
                plus.setOnClickListener(v -> {
                    menu.items.put(id, menu.items.get(id) + 1);
                    saveState();
                    Toast.makeText(this, "已加一份", Toast.LENGTH_SHORT).show();
                    if (dialogRef[0] != null) {
                        dialogRef[0].dismiss();
                    }
                    showSavedMenuDetail(menu);
                });
                row.addView(plus, new LinearLayout.LayoutParams(dp(56), dp(40)));

                Button minus = miniButton("-1");
                minus.setOnClickListener(v -> {
                    int next = menu.items.get(id) - 1;
                    if (next <= 0) {
                        menu.items.remove(id);
                    } else {
                        menu.items.put(id, next);
                    }
                    saveState();
                    Toast.makeText(this, "菜单已调整", Toast.LENGTH_SHORT).show();
                    if (dialogRef[0] != null) {
                        dialogRef[0].dismiss();
                    }
                    showSavedMenuDetail(menu);
                });
                row.addView(minus, new LinearLayout.LayoutParams(dp(56), dp(40)));

                Button remove = miniButton("删除");
                remove.setOnClickListener(v -> {
                    menu.items.remove(id);
                    saveState();
                    Toast.makeText(this, "已从菜单删除", Toast.LENGTH_SHORT).show();
                    if (dialogRef[0] != null) {
                        dialogRef[0].dismiss();
                    }
                    showSavedMenuDetail(menu);
                });
                row.addView(remove, new LinearLayout.LayoutParams(dp(72), dp(40)));
                box.addView(row);
            }
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        dialogRef[0] = new AlertDialog.Builder(this)
                .setTitle(menu.title + " · 查看调整")
                .setView(scroll)
                .setPositiveButton("返回列表", (dialog, which) -> showSavedMenusDialog())
                .setNegativeButton("关闭", null)
                .create();
        dialogRef[0].show();
    }

    private void showAddDishToSavedMenu(SavedMenu menu, AlertDialog parentDialog) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(6), dp(6), dp(6), dp(6));
        for (Dish dish : dishes) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(5), 0, dp(5));
            row.addView(text(dish.name + " · " + dish.category, 14, Color.rgb(38, 36, 33), false), new LinearLayout.LayoutParams(0, -2, 1));
            Button add = miniButton("添加");
            add.setOnClickListener(v -> {
                Integer count = menu.items.get(dish.id);
                menu.items.put(dish.id, count == null ? 1 : count + 1);
                saveState();
                Toast.makeText(this, "已加入已点菜单", Toast.LENGTH_SHORT).show();
                if (parentDialog != null) {
                    parentDialog.dismiss();
                }
                showSavedMenuDetail(menu);
            });
            row.addView(add, new LinearLayout.LayoutParams(dp(72), dp(40)));
            box.addView(row);
        }
        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        new AlertDialog.Builder(this)
                .setTitle("添加到已点菜单")
                .setView(scroll)
                .setNegativeButton("取消", null)
                .show();
    }

    private String savedMenuSummary(SavedMenu menu) {
        int count = 0;
        for (Integer value : menu.items.values()) {
            count += value;
        }
        return count + " 道";
    }

    private void showDishEditor(Dish original) {
        boolean creating = original == null;
        Dish dish = creating ? new Dish(newId(), mode, firstRealCategory(), "", "", "", Color.rgb(220, 87, 48), Color.rgb(255, 238, 177), new ArrayList<>()) : original;
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(6), dp(6), dp(6), dp(6));
        EditText name = input("菜名", dish.name);
        EditText subtitle = input("描述", dish.subtitle);
        EditText cat = input("分类", dish.category);
        EditText tags = input("标签，用逗号分隔", joinTags(dish.tags));
        form.addView(name);
        form.addView(subtitle);
        form.addView(cat);
        form.addView(tags);
        Button image = miniButton("上传/更换菜品图片");
        image.setEnabled(!creating);
        image.setText(creating ? "保存后可上传菜品图片" : "上传/更换菜品图片");
        image.setOnClickListener(v -> pickDishImage(dish));
        form.addView(image, new LinearLayout.LayoutParams(-1, dp(44)));

        new AlertDialog.Builder(this)
                .setTitle(creating ? "新增菜品" : "编辑菜品")
                .setView(form)
                .setPositiveButton("保存", (dialog, which) -> {
                    dish.name = value(name, "未命名菜品");
                    dish.subtitle = value(subtitle, "家常好吃");
                    dish.category = value(cat, firstRealCategory());
                    dish.tags = splitTags(tags.getText().toString());
                    dish.shortName = dish.name.length() > 0 ? dish.name.substring(0, 1) : "菜";
                    if (creating) {
                        dishes.add(0, dish);
                    }
                    saveState();
                    category = "全部";
                    renderAll();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickDishImage(Dish dish) {
        pendingImageDish = dish;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_DISH_IMAGE);
    }

    private void pickMealPhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_MEAL_PHOTO);
    }

    private Button miniButton(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        b.setTextSize(13);
        b.setTextColor(Color.rgb(70, 60, 52));
        b.setBackground(round(Color.rgb(255, 244, 232), 10));
        return b;
    }

    private EditText input(String hint, String value) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setSingleLine(true);
        return e;
    }

    private List<String> categoriesForMode() {
        List<String> values = new ArrayList<>();
        values.add("全部");
        if ("在家吃".equals(mode)) {
            values.addAll(Arrays.asList("肉菜", "素菜", "凉菜", "汤品", "主食", "饮品", "预约菜"));
        } else {
            values.addAll(Arrays.asList("火锅", "烤肉", "麻辣烫", "炒菜", "小吃", "自助餐"));
        }
        for (Dish dish : dishes) {
            if (dish.mode.equals(mode) && !values.contains(dish.category)) {
                values.add(dish.category);
            }
        }
        return values;
    }

    private String firstRealCategory() {
        return categoriesForMode().size() > 1 ? categoriesForMode().get(1) : "家常菜";
    }

    private List<Dish> filteredDishes() {
        List<Dish> result = new ArrayList<>();
        for (Dish dish : dishes) {
            if (dish.mode.equals(mode) && ("全部".equals(category) || dish.category.equals(category))) {
                result.add(dish);
            }
        }
        return result;
    }

    private List<Dish> modeDishes() {
        List<Dish> result = new ArrayList<>();
        for (Dish dish : dishes) {
            if (dish.mode.equals(mode)) {
                result.add(dish);
            }
        }
        return result;
    }

    private Dish findDish(String id) {
        for (Dish dish : dishes) {
            if (dish.id.equals(id)) {
                return dish;
            }
        }
        return null;
    }

    private void loadState() {
        SharedPreferences prefs = getSharedPreferences("family_recipe", MODE_PRIVATE);
        mealPhotoUri = prefs.getString("mealPhotoUri", "");
        String raw = prefs.getString("dishes", "");
        String savedRaw = prefs.getString("savedMenus", "");
        if (raw.isEmpty()) {
            seedDishes();
            saveState();
            return;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            dishes.clear();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                List<String> tags = new ArrayList<>();
                JSONArray tagArr = o.optJSONArray("tags");
                if (tagArr != null) {
                    for (int t = 0; t < tagArr.length(); t++) {
                        tags.add(tagArr.optString(t));
                    }
                }
                dishes.add(new Dish(
                        o.optString("id", newId()),
                        o.optString("mode", "在家吃"),
                        o.optString("category", "肉菜"),
                        o.optString("name", "未命名菜品"),
                        o.optString("subtitle", "家常好吃"),
                        o.optString("shortName", "菜"),
                        o.optInt("color", Color.rgb(220, 87, 48)),
                        o.optInt("bgColor", Color.rgb(255, 238, 177)),
                        tags,
                        o.optString("imageUri", "")
                ));
            }
            savedMenus.clear();
            if (!savedRaw.isEmpty()) {
                JSONArray menus = new JSONArray(savedRaw);
                for (int i = 0; i < menus.length(); i++) {
                    JSONObject o = menus.getJSONObject(i);
                    LinkedHashMap<String, Integer> items = new LinkedHashMap<>();
                    JSONObject itemObj = o.optJSONObject("items");
                    if (itemObj != null) {
                        JSONArray names = itemObj.names();
                        if (names != null) {
                            for (int n = 0; n < names.length(); n++) {
                                String key = names.optString(n);
                                items.put(key, itemObj.optInt(key, 1));
                            }
                        }
                    }
                    savedMenus.add(new SavedMenu(o.optString("id", "menu_" + i), o.optString("title", "家庭私厨菜单"), o.optLong("createdAt", 0), items));
                }
            }
        } catch (Exception e) {
            dishes.clear();
            savedMenus.clear();
            seedDishes();
            saveState();
        }
    }

    private void saveState() {
        try {
            JSONArray arr = new JSONArray();
            for (Dish dish : dishes) {
                JSONObject o = new JSONObject();
                o.put("id", dish.id);
                o.put("mode", dish.mode);
                o.put("category", dish.category);
                o.put("name", dish.name);
                o.put("subtitle", dish.subtitle);
                o.put("shortName", dish.shortName);
                o.put("color", dish.color);
                o.put("bgColor", dish.bgColor);
                o.put("imageUri", dish.imageUri == null ? "" : dish.imageUri);
                JSONArray tagArr = new JSONArray();
                for (String tag : dish.tags) {
                    tagArr.put(tag);
                }
                o.put("tags", tagArr);
                arr.put(o);
            }
            JSONArray menuArr = new JSONArray();
            for (SavedMenu menu : savedMenus) {
                JSONObject o = new JSONObject();
                o.put("id", menu.id);
                o.put("title", menu.title);
                o.put("createdAt", menu.createdAt);
                JSONObject items = new JSONObject();
                for (String key : menu.items.keySet()) {
                    items.put(key, menu.items.get(key));
                }
                o.put("items", items);
                menuArr.put(o);
            }
            getSharedPreferences("family_recipe", MODE_PRIVATE)
                    .edit()
                    .putString("dishes", arr.toString())
                    .putString("savedMenus", menuArr.toString())
                    .putString("mealPhotoUri", mealPhotoUri)
                    .apply();
        } catch (Exception ignored) {
        }
    }

    private void seedDishes() {
        add("在家吃", "肉菜", "西红柿炒鸡蛋（高甜）", "南方做法", "蛋", Color.rgb(250, 104, 62), "西红柿", "鸡蛋");
        add("在家吃", "肉菜", "红烧肉（家庭版）", "肥而不腻", "肉", Color.rgb(190, 67, 37), "五花肉", "冰糖");
        add("在家吃", "肉菜", "红烧小鸡腿（家庭版）", "汤汁拌饭", "腿", Color.rgb(220, 87, 48), "小鸡腿", "土豆");
        add("在家吃", "素菜", "麻婆豆腐", "超级下饭神器", "腐", Color.rgb(230, 72, 54), "韧豆腐", "肉末", "豆豉");
        add("在家吃", "素菜", "蒜蓉西兰花", "低负担，高纤维", "菜", Color.rgb(81, 169, 86), "西兰花", "蒜末");
        add("在家吃", "素菜", "清炒油菜", "快速小菜", "青", Color.rgb(95, 176, 94), "油菜");
        add("在家吃", "凉菜", "拍黄瓜拌木耳", "清爽开胃", "凉", Color.rgb(72, 170, 116), "黄瓜", "木耳");
        add("在家吃", "凉菜", "口水鸡家庭版", "辣度分开调", "鸡", Color.rgb(214, 78, 46), "鸡腿", "花生");
        add("在家吃", "汤品", "番茄豆腐汤", "酸甜热汤", "汤", Color.rgb(238, 92, 68), "番茄", "豆腐");
        add("在家吃", "汤品", "冬瓜丸子汤", "一锅有肉有菜", "汤", Color.rgb(117, 186, 148), "冬瓜", "丸子");
        add("在家吃", "主食", "葱油拌面", "十分钟主食", "面", Color.rgb(227, 154, 55), "面条", "葱油");
        add("在家吃", "主食", "鸡蛋火腿炒饭", "清冰箱神器", "饭", Color.rgb(244, 179, 64), "剩饭", "鸡蛋");
        add("在家吃", "饮品", "柠檬气泡水", "全家都能喝", "饮", Color.rgb(246, 190, 56), "柠檬", "气泡水");
        add("在家吃", "预约菜", "土豆炖牛腩", "周末炖一锅", "炖", Color.rgb(184, 88, 53), "牛腩", "土豆");
        add("下馆子", "火锅", "番茄鸳鸯锅", "孩子吃番茄，大人吃辣", "锅", Color.rgb(236, 84, 58), "番茄", "牛肉");
        add("下馆子", "火锅", "潮汕牛肉锅", "清爽不踩雷", "锅", Color.rgb(206, 75, 54), "牛肉", "沙茶");
        add("下馆子", "烤肉", "韩式烤肉套餐", "热闹，有参与感", "烤", Color.rgb(198, 88, 48), "五花肉", "生菜");
        add("下馆子", "烤肉", "日式烧肉饭组合", "省心套餐", "烧", Color.rgb(214, 101, 56), "牛肉", "米饭");
        add("下馆子", "麻辣烫", "骨汤麻辣烫", "每个人自己夹菜", "烫", Color.rgb(230, 73, 63), "骨汤", "丸子");
        add("下馆子", "麻辣烫", "麻辣拌", "想吃香辣就选它", "拌", Color.rgb(222, 57, 52), "宽粉", "青菜");
        add("下馆子", "炒菜", "小炒黄牛肉加时蔬", "一荤一素刚好", "炒", Color.rgb(204, 82, 48), "牛肉", "辣椒");
        add("下馆子", "小吃", "馄饨加锅贴", "不太饿时刚好", "点", Color.rgb(237, 160, 70), "馄饨", "锅贴");
        add("下馆子", "自助餐", "亲子自助餐", "各拿各的少纠结", "助", Color.rgb(84, 155, 208), "甜品", "热菜");
    }

    private void add(String mode, String category, String name, String subtitle, String shortName, int color, String... tags) {
        dishes.add(new Dish(newId(), mode, category, name, subtitle, shortName, color, Color.rgb(255, 238, 177), new ArrayList<>(Arrays.asList(tags))));
    }

    private String newId() {
        return "dish_" + System.currentTimeMillis() + "_" + random.nextInt(99999);
    }

    private String value(EditText input, String fallback) {
        String v = input.getText().toString().trim();
        return v.isEmpty() ? fallback : v;
    }

    private List<String> splitTags(String raw) {
        List<String> result = new ArrayList<>();
        for (String part : raw.split("[,， ]+")) {
            String tag = part.trim();
            if (!tag.isEmpty()) {
                result.add(tag);
            }
        }
        return result;
    }

    private String joinTags(List<String> tags) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < tags.size(); i++) {
            if (i > 0) {
                sb.append("，");
            }
            sb.append(tags.get(i));
        }
        return sb.toString();
    }

    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(true);
        t.setSingleLine(false);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }
        return t;
    }

    private GradientDrawable round(int color, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private GradientDrawable roundGradient(int radiusDp, int start, int end) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{start, end});
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private FrameLayout.LayoutParams match() {
        return new FrameLayout.LayoutParams(-1, -1);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private static class Dish {
        final String id;
        String mode;
        String category;
        String name;
        String subtitle;
        String shortName;
        int color;
        int bgColor;
        List<String> tags;
        String imageUri;

        Dish(String id, String mode, String category, String name, String subtitle, String shortName, int color, int bgColor, List<String> tags) {
            this(id, mode, category, name, subtitle, shortName, color, bgColor, tags, "");
        }

        Dish(String id, String mode, String category, String name, String subtitle, String shortName, int color, int bgColor, List<String> tags, String imageUri) {
            this.id = id;
            this.mode = mode;
            this.category = category;
            this.name = name;
            this.subtitle = subtitle;
            this.shortName = shortName;
            this.color = color;
            this.bgColor = bgColor;
            this.tags = tags;
            this.imageUri = imageUri;
        }
    }

    private static class SavedMenu {
        final String id;
        final String title;
        final long createdAt;
        final LinkedHashMap<String, Integer> items;

        SavedMenu(String id, String title, long createdAt, LinkedHashMap<String, Integer> items) {
            this.id = id;
            this.title = title;
            this.createdAt = createdAt;
            this.items = items;
        }
    }

    public class DishImageView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int color;
        private final int bgColor;
        private final String label;

        DishImageView(Activity context, String imageUri, int color, int bgColor, String label) {
            super(context);
            this.color = color;
            this.bgColor = bgColor;
            this.label = label;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(bgColor);
            canvas.drawRoundRect(new RectF(0, 0, w, h), dp(12), dp(12), paint);
            paint.setColor(Color.WHITE);
            canvas.drawOval(new RectF(w * .14f, h * .21f, w * .86f, h * .82f), paint);
            paint.setColor(Color.rgb(245, 214, 150));
            canvas.drawOval(new RectF(w * .21f, h * .28f, w * .79f, h * .76f), paint);
            paint.setColor(color);
            for (int i = 0; i < 7; i++) {
                float cx = w * (.32f + (i % 3) * .16f);
                float cy = h * (.39f + (i / 3) * .15f);
                canvas.drawRoundRect(new RectF(cx, cy, cx + w * .16f, cy + h * .12f), dp(8), dp(8), paint);
            }
            paint.setColor(Color.rgb(72, 151, 72));
            for (int i = 0; i < 5; i++) {
                canvas.drawCircle(w * (.29f + i * .12f), h * (.36f + (i % 2) * .18f), dp(3), paint);
            }
            paint.setColor(Color.argb(135, 255, 255, 255));
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTypeface(Typeface.DEFAULT_BOLD);
            paint.setTextSize(dp(20));
            canvas.drawText(label, w / 2, h * .59f, paint);
            paint.setTypeface(Typeface.DEFAULT);
        }
    }

    public class GachaMachineView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        GachaMachineView(Activity context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth();
            float h = getHeight();
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.rgb(255, 205, 54));
            c.drawRoundRect(new RectF(w * .14f, h * .17f, w * .86f, h * .92f), dp(30), dp(30), p);
            p.setColor(Color.rgb(255, 147, 36));
            c.drawRoundRect(new RectF(w * .23f, h * .29f, w * .77f, h * .55f), dp(18), dp(18), p);
            p.setColor(Color.argb(145, 255, 255, 255));
            c.drawRoundRect(new RectF(w * .28f, h * .31f, w * .72f, h * .50f), dp(14), dp(14), p);
            p.setColor(RED);
            c.drawRoundRect(new RectF(w * .31f, h * .18f, w * .69f, h * .24f), dp(18), dp(18), p);
            p.setColor(Color.rgb(253, 52, 45));
            c.drawCircle(w * .5f, h * .12f, dp(12), p);
            p.setColor(Color.rgb(86, 202, 218));
            c.drawRoundRect(new RectF(w * .36f, h * .58f, w * .64f, h * .70f), dp(8), dp(8), p);
            p.setColor(Color.rgb(253, 243, 205));
            for (int i = 0; i < 4; i++) {
                c.drawRoundRect(new RectF(w * (.19f + i * .17f), h * .75f, w * (.31f + i * .17f), h * .88f), dp(10), dp(10), p);
            }
            p.setColor(Color.rgb(126, 82, 45));
            p.setStrokeWidth(dp(4));
            c.drawLine(w * .15f, h * .92f, w * .07f, h * .98f, p);
            c.drawLine(w * .85f, h * .92f, w * .93f, h * .98f, p);
        }
    }
}
