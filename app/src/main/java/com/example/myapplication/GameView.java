package com.example.myapplication;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Random;

public class GameView extends View {

    public interface OnGameStateChangeListener {
        void onWin();
        void onLose();
        void onUpdateFlags(int flagsLeft);
    }

    private OnGameStateChangeListener listener;

    public void setOnGameStateChangeListener(OnGameStateChangeListener l) {
        listener = l;
    }

    private int rows = 9, cols = 9, mines = 10;
    private Cell[][] grid;
    private float cellSize;
    private Paint paint = new Paint();
    private boolean firstTap = true;
    private boolean gameOver = false;
    private int flagsLeft;
    private GestureDetector gestureDetector;

    public GameView(Context context) {
        super(context);
        init(context);
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private void init(Context context) {
        grid = new Cell[rows][cols];
        resetGrid();
        flagsLeft = mines;

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public void onLongPress(MotionEvent e) {
                int c = (int) (e.getX() / cellSize);
                int r = (int) (e.getY() / cellSize);
                toggleFlag(r, c);
            }
        });
    }

    public void reset() {
        firstTap = true;
        gameOver = false;
        flagsLeft = mines;
        resetGrid();
        invalidate();
        if (listener != null) listener.onUpdateFlags(flagsLeft);
    }

    private void resetGrid() {
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                grid[r][c] = new Cell();
    }

    private void placeMines(int avoidR, int avoidC) {
        Random rand = new Random();
        int placed = 0;
        while (placed < mines) {
            int r = rand.nextInt(rows);
            int c = rand.nextInt(cols);
            if ((r == avoidR && c == avoidC) || grid[r][c].isMine) continue;
            grid[r][c].isMine = true;
            placed++;
        }
        // tính số bom xung quanh
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c].isMine) continue;
                int cnt = 0;
                for (int dr = -1; dr <= 1; dr++)
                    for (int dc = -1; dc <= 1; dc++) {
                        int nr = r + dr, nc = c + dc;
                        if (nr >= 0 && nr < rows && nc >= 0 && nc < cols && grid[nr][nc].isMine) cnt++;
                    }
                grid[r][c].adjacentMines = cnt;
            }
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth(), height = getHeight();
        cellSize = Math.min(width / (float) cols, height / (float) rows);

        paint.setAntiAlias(true);
        paint.setTextSize(cellSize * 0.5f);
        paint.setTextAlign(Paint.Align.CENTER);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                float left = c * cellSize, top = r * cellSize;
                RectF rect = new RectF(left, top, left + cellSize, top + cellSize);

                // nền
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(grid[r][c].isRevealed ? 0xFFCCCCCC : 0xFF888888);
                canvas.drawRect(rect, paint);

                // viền
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0xFF444444);
                canvas.drawRect(rect, paint);

                // nội dung
                if (grid[r][c].isRevealed) {
                    if (grid[r][c].isMine) {
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(0xFFFF4444);
                        canvas.drawCircle(left + cellSize/2, top + cellSize/2, cellSize*0.2f, paint);
                    } else if (grid[r][c].adjacentMines > 0) {
                        paint.setColor(0xFF222222);
                        float cx = left + cellSize/2;
                        float cy = top + cellSize/2 - ((paint.descent()+paint.ascent())/2);
                        canvas.drawText(String.valueOf(grid[r][c].adjacentMines), cx, cy, paint);
                    }
                } else if (grid[r][c].isFlagged) {
                    paint.setStyle(Paint.Style.FILL);
                    paint.setColor(0xFF2222FF);
                    canvas.drawRect(left+cellSize*0.25f, top+cellSize*0.25f, left+cellSize*0.75f, top+cellSize*0.75f, paint);
                }
            }
        }
    }

    private boolean revealCell(int r, int c) {
        if (r < 0 || r >= rows || c < 0 || c >= cols) return false;
        Cell cell = grid[r][c];
        if (cell.isRevealed || cell.isFlagged) return false;
        cell.isRevealed = true;
        if (cell.isMine) return true;
        if (cell.adjacentMines == 0) {
            Queue<int[]> q = new ArrayDeque<>();
            q.add(new int[]{r,c});
            while(!q.isEmpty()){
                int[] p = q.poll();
                for (int dr = -1; dr <= 1; dr++)
                    for (int dc = -1; dc <= 1; dc++) {
                        int nr = p[0] + dr, nc = p[1] + dc;
                        if (nr>=0 && nr<rows && nc>=0 && nc<cols){
                            Cell ncell = grid[nr][nc];
                            if (!ncell.isRevealed && !ncell.isFlagged){
                                ncell.isRevealed = true;
                                if (ncell.adjacentMines==0) q.add(new int[]{nr,nc});
                            }
                        }
                    }
            }
        }
        return false;
    }

    private void revealAllMines() {
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (grid[r][c].isMine) grid[r][c].isRevealed = true;
    }

    private boolean checkWin() {
        for (int r = 0; r < rows; r++)
            for (int c = 0; c < cols; c++)
                if (!grid[r][c].isMine && !grid[r][c].isRevealed) return false;
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (gameOver) return true;
        gestureDetector.onTouchEvent(event);

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            int c = (int) (event.getX() / cellSize);
            int r = (int) (event.getY() / cellSize);
            if (r<0 || r>=rows || c<0 || c>=cols) return true;

            Cell cell = grid[r][c];
            if (!cell.isRevealed && !cell.isFlagged) {
                if (firstTap) { placeMines(r, c); firstTap = false; }
                boolean exploded = revealCell(r, c);
                if (exploded) {
                    revealAllMines();
                    gameOver = true;
                    if (listener != null) listener.onLose();
                } else if (checkWin()) {
                    gameOver = true;
                    if (listener != null) listener.onWin();
                }
            }
            invalidate();
            return true;
        }
        return gestureDetector.onTouchEvent(event) || super.onTouchEvent(event);
    }

    private void toggleFlag(int r, int c) {
        if (r<0 || r>=rows || c<0 || c>=cols) return;
        Cell cell = grid[r][c];
        if (cell.isRevealed) return;
        if (cell.isFlagged) { cell.isFlagged = false; flagsLeft++; }
        else if (flagsLeft > 0) { cell.isFlagged = true; flagsLeft--; }
        if (listener != null) listener.onUpdateFlags(flagsLeft);
        invalidate();
    }
}
