package com.example.myapplication;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private GameView gameView;
    private TextView flagCounter;
    private Button resetButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        gameView = findViewById(R.id.gameView);
        flagCounter = findViewById(R.id.flagCounter);
        resetButton = findViewById(R.id.resetButton);

        gameView.setOnGameStateChangeListener(new GameView.OnGameStateChangeListener() {
            @Override
            public void onWin() {
                Toast.makeText(MainActivity.this, "🎉 Bạn đã thắng!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onLose() {
                Toast.makeText(MainActivity.this, "💥 Bạn thua rồi!", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onUpdateFlags(int flagsLeft) {
                flagCounter.setText("Cờ còn lại: " + flagsLeft);
            }
        });

        resetButton.setOnClickListener(v -> gameView.reset());
    }
}
