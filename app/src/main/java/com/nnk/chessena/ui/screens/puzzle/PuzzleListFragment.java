package com.nnk.chessena.ui.screens.puzzle;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.navigation.Navigator;

/** Danh sách câu đố */
public class PuzzleListFragment extends Fragment {

    public PuzzleListFragment() {
        super(R.layout.fragment_puzzle_list);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        RecyclerView rv = view.findViewById(R.id.rv_puzzles);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(new PuzzleAdapter());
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
            h.number.setText(String.valueOf(i + 1));
            h.title.setText(p.title);
            h.subtitle.setText((p.sideToMove == 'w' ? "Trắng" : "Đen") + " đi • " + (p.solution.size() + 1) / 2 + " nước");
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
