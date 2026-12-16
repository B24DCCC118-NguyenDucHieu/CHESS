package com.nnk.chessena.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;

import com.nnk.chessena.R;
import com.nnk.chessena.ui.theme.AppColors;

import java.util.ArrayList;
import java.util.List;

/**
 * Biểu đồ đường Elo theo từng ván (tự vẽ bằng Canvas, không cần thư viện).
 * Trục dọc ghi Elo cao nhất / thấp nhất, chấm cuối là Elo hiện tại.
 */
public class EloChartView extends View {

    private final List<Double> points = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path line = new Path();
    private final Path area = new Path();
    private final float density;
    private int lineColor = AppColors.PRIMARY;

    public EloChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(2.5f * density);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        fillPaint.setStyle(Paint.Style.FILL);
        gridPaint.setColor(AppColors.SURFACE_HIGH);
        gridPaint.setStrokeWidth(density);
        textPaint.setColor(AppColors.TEXT_SECONDARY);
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11, getResources().getDisplayMetrics()));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    public void setPoints(List<Double> values) {
        points.clear();
        points.addAll(values);
        // tăng so với lúc đầu: xanh, giảm: đỏ
        lineColor = values.size() >= 2 && values.get(values.size() - 1) < values.get(0)
                ? AppColors.DANGER : AppColors.PRIMARY;
        if (!values.isEmpty()) {
            setContentDescription(getContext().getString(R.string.elo_chart_desc, values.size() - 1,
                    Math.round(values.get(0)), Math.round(values.get(values.size() - 1))));
        }
        fillPaint.setShader(null); // tạo lại gradient theo màu mới ở onDraw
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        fillPaint.setShader(null);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (points.size() < 2) return;

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (double p : points) {
            min = Math.min(min, p);
            max = Math.max(max, p);
        }
        if (max - min < 20) { // gần như không đổi: nới khoảng để đường không dính sát mép
            double mid = (max + min) / 2;
            min = mid - 10;
            max = mid + 10;
        }

        String maxLabel = String.valueOf(Math.round(max));
        String minLabel = String.valueOf(Math.round(min));
        float labelWidth = Math.max(textPaint.measureText(maxLabel), textPaint.measureText(minLabel));
        float pad = 8 * density;
        float left = getPaddingLeft() + labelWidth + pad;
        float right = getWidth() - getPaddingRight() - pad;
        float top = getPaddingTop() + pad;
        float bottom = getHeight() - getPaddingBottom() - pad;
        if (right <= left || bottom <= top) return;

        // lưới + nhãn Elo cao nhất / thấp nhất
        canvas.drawLine(left, top, right, top, gridPaint);
        canvas.drawLine(left, bottom, right, bottom, gridPaint);
        canvas.drawText(maxLabel, getPaddingLeft(), top + textPaint.getTextSize() / 3, textPaint);
        canvas.drawText(minLabel, getPaddingLeft(), bottom + textPaint.getTextSize() / 3, textPaint);

        int n = points.size();
        line.reset();
        area.reset();
        float x = left;
        float y = bottom;
        for (int i = 0; i < n; i++) {
            x = left + (right - left) * i / (n - 1);
            y = (float) (bottom - (points.get(i) - min) / (max - min) * (bottom - top));
            if (i == 0) {
                line.moveTo(x, y);
                area.moveTo(x, bottom);
            }
            line.lineTo(x, y);
            area.lineTo(x, y);
        }
        area.lineTo(right, bottom);
        area.close();

        if (fillPaint.getShader() == null) {
            int transparent = lineColor & 0x00FFFFFF;
            fillPaint.setShader(new LinearGradient(0, top, 0, bottom,
                    (lineColor & 0x00FFFFFF) | 0x55000000, transparent, Shader.TileMode.CLAMP));
        }
        linePaint.setColor(lineColor);
        canvas.drawPath(area, fillPaint);
        canvas.drawPath(line, linePaint);

        dotPaint.setColor(lineColor);
        canvas.drawCircle(x, y, 4.5f * density, dotPaint);
    }
}
