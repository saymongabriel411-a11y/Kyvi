package app.kyvi;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(48, 48, 48, 48);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        root.addView(logo, 240, 240);
        TextView text = new TextView(this);
        text.setText("Kyvi 0.2\n\nAtive a acessibilidade do Kyvi. Depois, arraste o puxador rosa da borda esquerda para abrir o menu.\n\nO serviço recebe as teclas do teclado para acionar os botões que você criar.");
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 32, 0, 32);
        root.addView(text);
        Button button = new Button(this);
        button.setText("Ativar");
        button.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(button);
        setContentView(root);
    }
}
