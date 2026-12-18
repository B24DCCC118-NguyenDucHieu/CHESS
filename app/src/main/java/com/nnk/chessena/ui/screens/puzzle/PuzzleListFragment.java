package com.nnk.chessena.ui.screens.puzzle;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.R;
import com.nnk.chessena.data.local.PuzzleProgressStore;
import com.nnk.chessena.ui.navigation.Navigator;

import java.util.HashSet;
import java.util.Set;

/** Danh sách câu đố */
public class PuzzleListFragment extends Fragment {

    private PuzzleProgressStore progress;
    private PuzzleAdapter adapter;
    private View cardDaily;
    /** Các câu đã giải lúc vẽ danh sách gần nhất */
    private Set<Integer> shownSolved = new HashSet<>();

    public PuzzleListFragment() {
        super(R.layout.fragment_puzzle_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView rv = view.findViewById(R.id.rv_puzzles);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        progress = new PuzzleProgressStore(requireContext());
        shownSolved = progress.solvedIds();
        adapter = new PuzzleAdapter();
        rv.setAdapter(adapter);
        cardDaily = view.findViewById(R.id.card_daily);
        ((ImageView) cardDaily.findViewById(R.id.iv_icon)).setImageResource(R.drawable.ic_bolt);
        renderDaily();
    }

    /** Thẻ "Câu đố hôm nay": tên câu, đã giải chưa, chuỗi ngày liên tiếp. */
    private void renderDaily() {
        long today = Puzzles.today();
        int index = Puzzles.dailyIndex(today);
        boolean done = progress.isDailySolved(today);
        int streak = progress.dailyStreak(today);
        String status = getString(done ? R.string.daily_done : R.string.daily_todo);
        ((TextView) cardDaily.findViewById(R.id.tv_title))
                .setText(getString(R.string.daily_title, getString(Puzzles.PUZZLES.get(index).title)));
        ((TextView) cardDaily.findViewById(R.id.tv_subtitle))
                .setText(streak > 0 ? getString(R.string.daily_streak, streak, status) : status);
        cardDaily.setOnClickListener(v -> Navigator.openPuzzle(requireContext(), index));
    }

    @Override
    public void onResume() {
        super.onResume();
        // quay lại từ màn giải đố: chỉ vẽ lại những câu vừa được giải
        if (adapter == null) return;
        renderDaily();
        Set<Integer> now = progress.solvedIds();
        for (int i = 0; i < Puzzles.PUZZLES.size(); i++) {
            int id = Puzzles.PUZZLES.get(i).id;
            if (now.contains(id) != shownSolved.contains(id)) adapter.notifyItemChanged(i);
        }
        shownSolved = now;
    }

    private class PuzzleAdapter extends RecyclerView.Adapter<PuzzleAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_puzzle, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder h, int i) {
            Puzzle p = Puzzles.PUZZLES.get(i);
            boolean solved = progress.isSolved(p.id);
            h.number.setText(solved ? "✓" : String.valueOf(i + 1));
            h.title.setText(p.title);
            String side = getString(p.sideToMove == 'w' ? R.string.color_white : R.string.color_black);
            int moves = (p.solution.size() + 1) / 2;
            String sub = getResources().getQuantityString(R.plurals.puzzle_subtitle, moves, side, moves);
            h.subtitle.setText(solved ? getString(R.string.puzzle_subtitle_solved, sub) : sub);
            h.rating.setText(String.valueOf(p.rating));
            h.itemView.setOnClickListener(v -> Navigator.openPuzzle(requireContext(), h.getBindingAdapterPosition()));
        }

        @Override
        public int getItemCount() {
            return Puzzles.PUZZLES.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            final TextView number;
            final TextView title;
            final TextView subtitle;
            final TextView rating;

            ViewHolder(View v) {
                super(v);
                number = v.findViewById(R.id.tv_number);
                title = v.findViewById(R.id.tv_title);
                subtitle = v.findViewById(R.id.tv_subtitle);
                rating = v.findViewById(R.id.tv_rating);
            }
        }
    }
}
