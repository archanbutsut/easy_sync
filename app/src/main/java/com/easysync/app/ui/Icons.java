package com.easysync.app.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Stroke icons drawn on a 24x24 grid, so the UI needs no drawable resources. */
public final class Icons {
    public static final int HOME = 0;
    public static final int API = 1;
    public static final int LIST = 2;
    public static final int SETTINGS = 3;

    private Icons() {
    }

    public static final class IconView extends View {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private int type;

        public IconView(Context context, int type, int color) {
            super(context);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            stroke.setStrokeWidth(1.8f);
            fill.setStyle(Paint.Style.FILL);
            set(type, color);
        }

        public void set(int type, int color) {
            this.type = type;
            stroke.setColor(color);
            fill.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            float scale = Math.min(getWidth(), getHeight()) / 24f;
            canvas.save();
            canvas.scale(scale, scale);
            path.reset();

            switch (type) {
                case HOME:
                    path.moveTo(4, 11);
                    path.lineTo(12, 4);
                    path.lineTo(20, 11);
                    path.moveTo(6, 9.5f);
                    path.lineTo(6, 20);
                    path.lineTo(18, 20);
                    path.lineTo(18, 9.5f);
                    path.moveTo(10, 20);
                    path.lineTo(10, 14);
                    path.lineTo(14, 14);
                    path.lineTo(14, 20);
                    break;
                case API:
                    path.moveTo(8, 7);
                    path.lineTo(3, 12);
                    path.lineTo(8, 17);
                    path.moveTo(16, 7);
                    path.lineTo(21, 12);
                    path.lineTo(16, 17);
                    path.moveTo(14, 5);
                    path.lineTo(10, 19);
                    break;
                case LIST:
                    path.moveTo(9, 7);
                    path.lineTo(20, 7);
                    path.moveTo(9, 12);
                    path.lineTo(20, 12);
                    path.moveTo(9, 17);
                    path.lineTo(20, 17);
                    canvas.drawCircle(4.8f, 7, 1.3f, fill);
                    canvas.drawCircle(4.8f, 12, 1.3f, fill);
                    canvas.drawCircle(4.8f, 17, 1.3f, fill);
                    break;
                default:
                    path.moveTo(4, 8);
                    path.lineTo(6.5f, 8);
                    path.moveTo(11.5f, 8);
                    path.lineTo(20, 8);
                    path.addCircle(9, 8, 2.5f, Path.Direction.CW);
                    path.moveTo(4, 16);
                    path.lineTo(12.5f, 16);
                    path.moveTo(17.5f, 16);
                    path.lineTo(20, 16);
                    path.addCircle(15, 16, 2.5f, Path.Direction.CW);
                    break;
            }

            canvas.drawPath(path, stroke);
            canvas.restore();
        }
    }
}
