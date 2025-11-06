package ma.projet.restclient;

import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import ma.projet.restclient.adapter.CompteAdapter;
import ma.projet.restclient.entities.Compte;
import ma.projet.restclient.repository.CompteRepository;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity 
    implements CompteAdapter.OnDeleteClickListener, CompteAdapter.OnUpdateClickListener {

    private RecyclerView recyclerView;
    private CompteAdapter adapter;
    private RadioGroup formatGroup;
    private FloatingActionButton addButton;
    private CompteRepository compteRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialisation des vues
        recyclerView = findViewById(R.id.recyclerView);
        formatGroup = findViewById(R.id.formatGroup);
        addButton = findViewById(R.id.fabAdd);

        // Configuration du RecyclerView
        setupRecyclerView();

        // Configuration des écouteurs
        setupListeners();

        // Chargement initial des données au format JSON
        loadData("JSON");
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CompteAdapter(this, this);
        recyclerView.setAdapter(adapter);
    }

    private void setupListeners() {
        // Écouteur pour le changement de format (JSON/XML)
        formatGroup.setOnCheckedChangeListener((group, checkedId) -> {
            String format = checkedId == R.id.radioJson ? "JSON" : "XML";
            loadData(format);
        });

        // Écouteur pour le bouton d'ajout
        addButton.setOnClickListener(v -> showAddCompteDialog());
    }

    private void loadData(String format) {
        // Création d'une nouvelle instance du repository avec le format spécifié
        compteRepository = new CompteRepository(format);
        
        // Récupération des comptes depuis le serveur
        compteRepository.getAllCompte(new Callback<List<Compte>>() {
            @Override
            public void onResponse(Call<List<Compte>> call, Response<List<Compte>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Mise à jour de l'adaptateur avec les nouvelles données
                    adapter.updateData(response.body());
                } else {
                    showToast("Erreur lors du chargement des données");
                }
            }

            @Override
            public void onFailure(Call<List<Compte>> call, Throwable t) {
                showToast("Erreur de connexion: " + t.getMessage());
            }
        });
    }

    private void showAddCompteDialog() {
        // Création de la vue de la boîte de dialogue
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_compte, null);
        
        // Récupération des vues
        com.google.android.material.textfield.TextInputEditText etSolde = 
            dialogView.findViewById(R.id.etSolde);
        RadioGroup typeGroup = dialogView.findViewById(R.id.typeGroup);

        // Création et affichage de la boîte de dialogue
        new AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Ajouter un compte")
            .setPositiveButton("Ajouter", (dialog, which) -> {
                // Récupération des valeurs saisies
                String soldeStr = etSolde.getText().toString();
                if (soldeStr.isEmpty()) {
                    showToast("Veuillez saisir un solde");
                    return;
                }

                double solde = Double.parseDouble(soldeStr);
                String type = typeGroup.getCheckedRadioButtonId() == R.id.radioCourant 
                    ? "COURANT" : "EPARGNE";
                
                // Création d'un nouveau compte
                String dateCreation = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(Calendar.getInstance().getTime());
                
                Compte compte = new Compte(null, solde, type, dateCreation);
                
                // Ajout du compte
                addCompte(compte);
            })
            .setNegativeButton("Annuler", null)
            .show();
    }

    private void addCompte(Compte compte) {
        compteRepository.addCompte(compte, new Callback<Compte>() {
            @Override
            public void onResponse(Call<Compte> call, Response<Compte> response) {
                if (response.isSuccessful()) {
                    showToast("Compte ajouté avec succès");
                    // Recharger les données
                    loadData(formatGroup.getCheckedRadioButtonId() == R.id.radioJson ? "JSON" : "XML");
                } else {
                    showToast("Erreur lors de l'ajout du compte");
                }
            }

            @Override
            public void onFailure(Call<Compte> call, Throwable t) {
                showToast("Erreur de connexion: " + t.getMessage());
            }
        });
    }

    @Override
    public void onUpdateClick(Compte compte) {
        showUpdateCompteDialog(compte);
    }

    private void showUpdateCompteDialog(Compte compte) {
        // Création de la vue de la boîte de dialogue
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_add_compte, null);
        
        // Récupération des vues
        com.google.android.material.textfield.TextInputEditText etSolde = 
            dialogView.findViewById(R.id.etSolde);
        RadioGroup typeGroup = dialogView.findViewById(R.id.typeGroup);
        
        // Pré-remplissage des champs
        etSolde.setText(String.valueOf(compte.getSolde()));
        if (compte.getType().equalsIgnoreCase("COURANT")) {
            typeGroup.check(R.id.radioCourant);
        } else {
            typeGroup.check(R.id.radioEpargne);
        }

        // Création et affichage de la boîte de dialogue
        new AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Modifier le compte")
            .setPositiveButton("Enregistrer", (dialog, which) -> {
                // Récupération des valeurs modifiées
                String soldeStr = etSolde.getText().toString();
                if (soldeStr.isEmpty()) {
                    showToast("Veuillez saisir un solde");
                    return;
                }

                double solde = Double.parseDouble(soldeStr);
                String type = typeGroup.getCheckedRadioButtonId() == R.id.radioCourant 
                    ? "COURANT" : "EPARGNE";
                
                // Mise à jour du compte
                compte.setSolde(solde);
                compte.setType(type);
                
                // Appel de la méthode de mise à jour
                updateCompte(compte);
            })
            .setNegativeButton("Annuler", null)
            .show();
    }

    private void updateCompte(Compte compte) {
        compteRepository.updateCompte(compte.getId(), compte, new Callback<Compte>() {
            @Override
            public void onResponse(Call<Compte> call, Response<Compte> response) {
                if (response.isSuccessful()) {
                    showToast("Compte mis à jour avec succès");
                    // Recharger les données
                    loadData(formatGroup.getCheckedRadioButtonId() == R.id.radioJson ? "JSON" : "XML");
                } else {
                    showToast("Erreur lors de la mise à jour du compte");
                }
            }

            @Override
            public void onFailure(Call<Compte> call, Throwable t) {
                showToast("Erreur de connexion: " + t.getMessage());
            }
        });
    }

    @Override
    public void onDeleteClick(Compte compte) {
        // Boîte de dialogue de confirmation
        new AlertDialog.Builder(this)
            .setTitle("Confirmer la suppression")
            .setMessage("Êtes-vous sûr de vouloir supprimer ce compte ?")
            .setPositiveButton("Supprimer", (dialog, which) -> deleteCompte(compte))
            .setNegativeButton("Annuler", null)
            .show();
    }

    private void deleteCompte(Compte compte) {
        compteRepository.deleteCompte(compte.getId(), new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    showToast("Compte supprimé avec succès");
                    // Recharger les données
                    loadData(formatGroup.getCheckedRadioButtonId() == R.id.radioJson ? "JSON" : "XML");
                } else {
                    showToast("Erreur lors de la suppression du compte");
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                showToast("Erreur de connexion: " + t.getMessage());
            }
        });
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
