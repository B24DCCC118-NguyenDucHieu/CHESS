package com.nnk.chessena;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.nnk.chessena.ui.navigation.BaseActivity;
import com.nnk.chessena.ui.screens.home.HomeFragment;
import com.nnk.chessena.ui.screens.learn.LearnFragment;
import com.nnk.chessena.ui.screens.profile.ProfileFragment;
import com.nnk.chessena.ui.screens.profile.ProfileViewModel;
import com.nnk.chessena.ui.screens.puzzle.PuzzleListFragment;
import com.nnk.chessena.ui.screens.ranking.RankingFragment;

/**
 * Màn hình chính với thanh điều hướng dưới gồm 5 tab.
 * Mỗi tab là một Fragment; chuyển tab bằng show/hide nên trạng thái từng tab được giữ lại.
 */
public class MainActivity extends BaseActivity {

    private static final int[] TAB_IDS = {
            R.id.nav_home, R.id.nav_puzzles, R.id.nav_learn, R.id.nav_ranking, R.id.nav_profile,
    };

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottom_nav);
        bottomNav.setOnItemSelectedListener(item -> {
            showTab(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) showTab(R.id.nav_home);

        // Đang ở tab khác mà bấm Back thì về Trang chủ, ở Trang chủ thì thoát app
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bottomNav.getSelectedItemId() != R.id.nav_home) {
                    bottomNav.setSelectedItemId(R.id.nav_home);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                    setEnabled(true);
                }
            }
        });
    }

    /** Quay lại từ màn khác (vd. vừa chơi online xong): tải lại Elo + lịch sử đấu */
    @Override
    protected void onRestart() {
        super.onRestart();
        new ViewModelProvider(this).get(ProfileViewModel.class).refresh();
    }

    /** Chuyển sang tab [id] (dùng cho các lối tắt trên Trang chủ). */
    public void selectTab(int id) {
        bottomNav.setSelectedItemId(id);
    }

    private void showTab(int id) {
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        for (int tabId : TAB_IDS) {
            Fragment f = fm.findFragmentByTag(tag(tabId));
            if (f != null && tabId != id) tx.hide(f);
        }
        Fragment target = fm.findFragmentByTag(tag(id));
        if (target == null) {
            tx.add(R.id.fragment_container, createTab(id), tag(id));
        } else {
            tx.show(target);
        }
        tx.commit();
    }

    private static String tag(int id) {
        return "tab_" + id;
    }

    private static Fragment createTab(int id) {
        if (id == R.id.nav_puzzles) return new PuzzleListFragment();
        if (id == R.id.nav_learn) return new LearnFragment();
        if (id == R.id.nav_ranking) return new RankingFragment();
        if (id == R.id.nav_profile) return new ProfileFragment();
        return new HomeFragment();
    }
}
