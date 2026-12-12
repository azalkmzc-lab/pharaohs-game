package com.mahmoud.pharaohs;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.Window;
import android.view.WindowManager;

import java.util.ArrayList;

public class Main extends Activity {
    private GameView gameView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        gameView = new GameView(this);
        setContentView(gameView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        gameView.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        gameView.pause();
    }

    public static class GameView extends SurfaceView implements SurfaceHolder.Callback {
        private GameThread thread;
        private Paint paint;
        private Player player;
        private ArrayList<Obstacle> obstacles;
        private long lastObstacleTime;
        private int score;
        private int highScore;
        private boolean gameOver;
        private int screenW, screenH;
        private SharedPreferences prefs;

        public GameView(Context context) {
            super(context);
            getHolder().addCallback(this);
            paint = new Paint();
            player = new Player();
            obstacles = new ArrayList<>();
            prefs = context.getSharedPreferences("pharaohs", Context.MODE_PRIVATE);
            highScore = prefs.getInt("high", 0);
            setFocusable(true);
        }

        @Override
        public void surfaceCreated(SurfaceHolder holder) {
            thread = new GameThread(getHolder(), this);
            thread.setRunning(true);
            thread.start();
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            screenW = width;
            screenH = height;
            if (player.x == 0 && player.y == 0) {
                player.x = screenW / 4;
                player.y = screenH - 200;
            }
        }

        @Override
        public void surfaceDestroyed(SurfaceHolder holder) {
            boolean retry = true;
            while (retry) {
                try {
                    thread.setRunning(false);
                    thread.join();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
                retry = false;
            }
        }

        public void update() {
            if (gameOver) return;
            player.update(screenW, screenH);
            long now = System.currentTimeMillis();
            if (now - lastObstacleTime > 1100) {
                obstacles.add(new Obstacle(screenW, screenH));
                lastObstacleTime = now;
            }
            for (int i = obstacles.size() - 1; i >= 0; i--) {
                Obstacle o = obstacles.get(i);
                o.update();
                if (Rect.intersects(player.getRect(), o.getRect())) {
                    gameOver = true;
                    if (score > highScore) {
                        highScore = score;
                        prefs.edit().putInt("high", highScore).apply();
                    }
                }
                if (o.x + o.w < 0) {
                    obstacles.remove(i);
                    score++;
                }
            }
        }

        public void draw(Canvas canvas) {
            if (canvas == null) return;
            canvas.drawColor(Color.parseColor("#0b1026"));
            paint.setColor(Color.parseColor("#8b4513"));
            canvas.drawRect(0, screenH - 160, screenW, screenH, paint);
            paint.setColor(Color.parseColor("#a0522d"));
            Path p1 = new Path();
            p1.moveTo(0, screenH - 160);
            p1.lineTo(screenW / 4, screenH - 420);
            p1.lineTo(screenW / 2, screenH - 160);
            p1.close();
            canvas.drawPath(p1, paint);
            paint.setColor(Color.parseColor("#5d2e10"));
            canvas.drawLine(0, screenH - 160, screenW / 4, screenH - 420, paint);
            canvas.drawLine(screenW / 2, screenH - 160, screenW / 4, screenH - 420, paint);
            paint.setColor(Color.YELLOW);
            canvas.drawCircle(screenW - 120, 120, 70, paint);
            paint.setColor(Color.parseColor("#ffd700"));
            canvas.drawRect(player.x, player.y, player.x + player.w, player.y + player.h, paint);
            paint.setColor(Color.BLACK);
            paint.setTextSize(45);
            canvas.drawText("الفراعنة", 40, 80, paint);
            canvas.drawText("النقاط: " + score, 40, 140, paint);
            canvas.drawText("الأعلى: " + highScore, 40, 200, paint);
            for (Obstacle o : obstacles) {
                o.draw(canvas, paint);
            }
            if (gameOver) {
                paint.setColor(Color.RED);
                paint.setTextSize(70);
                canvas.drawText("انتهت اللعبة", screenW / 2f - 300, screenH / 2f, paint);
                paint.setColor(Color.WHITE);
                paint.setTextSize(45);
                canvas.drawText("النقاط: " + score, screenW / 2f - 120, screenH / 2f + 90, paint);
                canvas.drawText("اضغط لإعادة التشغيل", screenW / 2f - 280, screenH / 2f + 170, paint);
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                if (gameOver) {
                    reset();
                } else {
                    player.jump();
                }
            }
            return true;
        }

        public void pause() {
            thread.setRunning(false);
        }

        public void resume() {
            thread.setRunning(true);
        }

        private void reset() {
            gameOver = false;
            score = 0;
            obstacles.clear();
            player.x = screenW / 4;
            player.y = screenH - 200;
            player.vy = 0;
            player.grounded = true;
            lastObstacleTime = System.currentTimeMillis();
        }

        class GameThread extends Thread {
            private SurfaceHolder surfaceHolder;
            private GameView gameView;
            private boolean running = false;

            public GameThread(SurfaceHolder surfaceHolder, GameView gameView) {
                this.surfaceHolder = surfaceHolder;
                this.gameView = gameView;
            }

            public void setRunning(boolean running) {
                this.running = running;
            }

            @Override
            public void run() {
                Canvas canvas;
                while (running) {
                    canvas = null;
                    try {
                        canvas = surfaceHolder.lockCanvas(null);
                        synchronized (surfaceHolder) {
                            gameView.update();
                            gameView.draw(canvas);
                        }
                    } finally {
                        if (canvas != null) {
                            surfaceHolder.unlockCanvasAndPost(canvas);
                        }
                    }
                    try {
                        Thread.sleep(16);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }

        class Player {
            float x, y, w = 60, h = 60;
            float vy = 0;
            boolean grounded = false;

            void update(int sw, int sh) {
                vy += 1.6f;
                y += vy;
                if (y + h > sh - 160) {
                    y = sh - 160 - h;
                    vy = 0;
                    grounded = true;
                } else {
                    grounded = false;
                }
            }

            void jump() {
                if (grounded) {
                    vy = -23f;
                }
            }

            Rect getRect() {
                return new Rect((int) x, (int) y, (int) (x + w), (int) (y + h));
            }
        }

        class Obstacle {
            float x, y, w = 50, h = 90;
            float vx = -13f;

            Obstacle(int sw, int sh) {
                x = sw + 60;
                y = sh - 160 - h;
            }

            void update() {
                x += vx;
            }

            void draw(Canvas c, Paint p) {
                p.setColor(Color.parseColor("#8b0000"));
                c.drawRect(x, y, x + w, y + h, p);
                p.setColor(Color.BLACK);
                p.setTextSize(30);
                c.drawText("مومياء", x + 5, y + h / 2f, p);
            }

            Rect getRect() {
                return new Rect((int) x, (int) y, (int) (x + w), (int) (y + h));
            }
        }
    }
}