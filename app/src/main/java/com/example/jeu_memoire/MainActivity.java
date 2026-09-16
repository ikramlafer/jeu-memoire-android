package com.example.jeu_memoire;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    // ----- Constantes du jeu -----
    private static final String[] SYMBOLES =
            {"\uD83C\uDF4E", "\uD83C\uDF4C", "\uD83C\uDF47", "\uD83C\uDF53",
                    "\uD83E\uDD5D", "\uD83C\uDF4D", "\uD83E\uDD65", "\uD83C\uDF52"};
    private static final int COLONNES = 4;
    private static final String DOS = "?";

    // ----- Vues -----
    private GridLayout plateau;
    private TextView tvCoups, tvPaires, tvChrono, tvMessage;
    private Button btnRejouer;

    // ----- État du jeu -----
    private Button premiereCarte = null;
    private Button deuxiemeCarte = null;
    private boolean blocage = false;
    private int coups = 0;
    private int pairesTrouvees = 0;
    private int secondes = 0;
    private boolean chronoActif = false;

    // ----- Chronomètre -----
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticTac = new Runnable() {
        @Override
        public void run() {
            secondes++;
            tvChrono.setText(String.format(Locale.getDefault(),
                    "%02d:%02d", secondes / 60, secondes % 60));
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 1) Récupérer les vues déclarées dans activity_main.xml
        plateau    = findViewById(R.id.plateau);
        tvCoups    = findViewById(R.id.tvCoups);
        tvPaires   = findViewById(R.id.tvPaires);
        tvChrono   = findViewById(R.id.tvChrono);
        tvMessage  = findViewById(R.id.tvMessage);
        btnRejouer = findViewById(R.id.btnRejouer);

        // 2) Bouton "Nouvelle partie"
        btnRejouer.setOnClickListener(v -> nouvellePartie());

        // 3) Démarrer une première partie
        nouvellePartie();
    }

    // ---------------------------------------------------
    // Construire le plateau : 16 boutons mélangés
    // ---------------------------------------------------
    private void creerPlateau() {
        plateau.removeAllViews();
        plateau.setColumnCount(COLONNES);

        // Chaque symbole apparaît 2 fois => 8 paires
        List<String> cartes = new ArrayList<>();
        for (String s : SYMBOLES) {
            cartes.add(s);
            cartes.add(s);
        }
        Collections.shuffle(cartes);

        int taille = dp(72);
        int marge  = dp(4);

        for (String symbole : cartes) {
            Button carte = new Button(this);
            carte.setText(DOS);
            carte.setTag(symbole);                       // le symbole reste caché dans le tag
            carte.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
            carte.setAllCaps(false);
            carte.setGravity(Gravity.CENTER);
            carte.setTextColor(ContextCompat.getColor(this, R.color.texte_doux));
            carte.setBackgroundResource(R.drawable.carte_dos);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width  = taille;
            params.height = taille;
            params.setMargins(marge, marge, marge, marge);
            carte.setLayoutParams(params);

            carte.setOnClickListener(this::retournerCarte);

            plateau.addView(carte);
        }
    }

    // ---------------------------------------------------
    // Clic sur une carte
    // ---------------------------------------------------
    private void retournerCarte(View v) {
        Button carte = (Button) v;

        if (blocage) return;                                   // animation en cours
        if (!DOS.equals(carte.getText().toString())) return;   // déjà retournée

        if (!chronoActif) demarrerChrono();                    // 1er clic = départ du temps

        // Montrer la face
        carte.setText((String) carte.getTag());
        carte.setBackgroundResource(R.drawable.carte_face);
        carte.setTextColor(ContextCompat.getColor(this, R.color.fond));

        if (premiereCarte == null) {
            premiereCarte = carte;
            return;
        }

        deuxiemeCarte = carte;
        coups++;
        tvCoups.setText(String.valueOf(coups));
        verifierPaire();
    }

    // ---------------------------------------------------
    // Comparer les deux cartes retournées
    // ---------------------------------------------------
    private void verifierPaire() {
        String s1 = (String) premiereCarte.getTag();
        String s2 = (String) deuxiemeCarte.getTag();

        if (s1.equals(s2)) {
            premiereCarte.setBackgroundResource(R.drawable.carte_trouvee);
            deuxiemeCarte.setBackgroundResource(R.drawable.carte_trouvee);
            pairesTrouvees++;
            tvPaires.setText(pairesTrouvees + " / " + SYMBOLES.length);
            reinitialiserTour();

            if (pairesTrouvees == SYMBOLES.length) terminerPartie();

        } else {
            blocage = true;
            final Button c1 = premiereCarte;
            final Button c2 = deuxiemeCarte;
            reinitialiserTour();

            handler.postDelayed(() -> {
                cacher(c1);
                cacher(c2);
                blocage = false;
            }, 800);
        }
    }

    private void cacher(Button carte) {
        carte.setText(DOS);
        carte.setBackgroundResource(R.drawable.carte_dos);
        carte.setTextColor(ContextCompat.getColor(this, R.color.texte_doux));
    }

    private void reinitialiserTour() {
        premiereCarte = null;
        deuxiemeCarte = null;
    }

    // ---------------------------------------------------
    // Chronomètre
    // ---------------------------------------------------
    private void demarrerChrono() {
        chronoActif = true;
        handler.postDelayed(ticTac, 1000);
    }

    private void arreterChrono() {
        chronoActif = false;
        handler.removeCallbacks(ticTac);
    }

    // ---------------------------------------------------
    // Fin de partie
    // ---------------------------------------------------
    private void terminerPartie() {
        arreterChrono();
        tvMessage.setVisibility(View.VISIBLE);
        tvMessage.setText(getString(R.string.gagne, coups, tvChrono.getText().toString()));
    }

    // ---------------------------------------------------
    // Nouvelle partie
    // ---------------------------------------------------
    private void nouvellePartie() {
        arreterChrono();
        handler.removeCallbacksAndMessages(null);

        coups = 0;
        pairesTrouvees = 0;
        secondes = 0;
        blocage = false;
        reinitialiserTour();

        tvCoups.setText("0");
        tvPaires.setText("0 / " + SYMBOLES.length);
        tvChrono.setText("00:00");
        tvMessage.setVisibility(View.GONE);

        creerPlateau();
    }

    // Convertir des dp en pixels
    private int dp(int valeur) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, valeur, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
    }
}