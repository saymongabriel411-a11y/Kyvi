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
        root.addView(logo, 320, 320);
        TextView text = new TextView(this);
        text.setText("Kyvi 0.1\n\nAtive o serviço de acessibilidade do Kyvi para mostrar o painel flutuante. Ele é usado só para fazer os toques da sua macro.");
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, 48, 0, 48);
        root.addView(text);
        Button button = new Button(this);
        button.setText("Ativar");
        button.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(button);
        setContentView(root);
    }
}
