package com.white_vault.app;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.card.MaterialCardView;
import com.white_vault.app.data_base.DataBase;
import com.white_vault.app.data_base.DataBaseOperator;
import com.white_vault.app.data_base.Document;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DocumentsFragment extends Fragment {

    Context context;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    LinearLayout document_container;
    ImageButton add_button;
    DataBase db = DataBaseOperator.getDatabase();
    private ActivityResultLauncher<String[]> filePicker;
    private String pendingFilename;
    private String pendingIdentifier;
    private String pendingDescription;
    Cryptographic cryptographic = new Cryptographic();


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_documents, container, false);

        document_container = view.findViewById(R.id.document_container);
        add_button = view.findViewById(R.id.add_document);

        context = getContext();

        loadDocuments();

        add_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_document, null);

                EditText NewFileName = dialogView.findViewById(R.id.new_file_name);
                EditText NewDescription = dialogView.findViewById(R.id.new_description);

                TextView title = new TextView(requireContext());
                title.setText("Add New Document");
                title.setTextSize(20);
                title.setPadding(50, 40, 30, 20);

                AlertDialog dialog = new AlertDialog.Builder(context)
                        .setCustomTitle(title)
                        .setView(dialogView)
                        .setPositiveButton("Choose File", (dialogInterface, which) -> {

                            pendingIdentifier = generateIdentifier();
                            pendingFilename = NewFileName.getText().toString().trim();
                            pendingDescription = NewDescription.getText().toString().trim();

                            filePicker.launch(new String[]{"application/pdf"});

                        }).setNegativeButton("Cancel", null).create();

                dialog.show();

                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#80fe80"));
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#ff746c"));

            }
        });

        filePicker = registerForActivityResult(new ActivityResultContracts.OpenDocument(),
                uri -> {
                    if (uri != null) {
                        encodeAndSaveFile(uri);
                    }
                }
        );

        return view;
    }

    public void addCard(LinearLayout container, int iconResId, String identifier, String file_name, String date) {

        View cardView = LayoutInflater.from(context).inflate(R.layout.item_document, container, false);
        MaterialCardView card = cardView.findViewById(R.id.document_card);

        ImageView icon = cardView.findViewById(R.id.document_icon);
        TextView nameView = cardView.findViewById(R.id.document_name);
        TextView dateView = cardView.findViewById(R.id.document_date);

        icon.setImageResource(iconResId);
        nameView.setText(file_name);
        dateView.setText(date);

        card.setOnClickListener(v -> {
            fetchDocumentDetails(identifier);
        });

        container.addView(cardView);
    }

    private void fetchDocumentDetails(String identifier) {

        databaseExecutor.execute(() -> {
            Document document = db.documentDao().getValue(identifier);
            requireActivity().runOnUiThread(() -> {
                if (document != null) {
                    showDocumentDetails(document);
                }
            });
        });
    }

    private void showDocumentDetails(Document document){

        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_show_document, null);

        TextView nameView = dialogView.findViewById(R.id.nameView);
        TextView dateView = dialogView.findViewById(R.id.dateView);
        TextView descriptionView = dialogView.findViewById(R.id.descriptionView);

        nameView.setText("File Name :" + document.document_name);
        dateView.setText("Date :" + document.date);
        descriptionView.setText("Decription :" + document.description);

        TextView title = new TextView(requireContext());
        title.setText("Document Details");
        title.setTextSize(20);
        title.setPadding(50, 40, 30, 20);

        AlertDialog dialog =  new AlertDialog.Builder(context)
                .setCustomTitle(title)
                .setView(dialogView)
                .setPositiveButton("Open", (dialogInterface, which) -> {
                    Intent intent = new Intent(context, DocumentViewActivity.class);
                    intent.putExtra("id", document.identifier);
                    startActivity(intent);
                })
                .setNegativeButton("Delete", (dialogInterface, which) -> {

                    new AlertDialog.Builder(context)
                            .setTitle("Delete Document")
                            .setMessage("Are you sure you want to delete context document ?")
                            .setPositiveButton("Delete", (d, w) -> {
                                deleteDocument(document.identifier);
                            })
                            .setNegativeButton("Cancel", null).show();
                }).create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#80ef80"));
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#ff746c"));

    }

    private void loadDocuments() {

        databaseExecutor.execute(() -> {
            List<Document> documents = db.documentDao().getAllDocuments();
            requireActivity().runOnUiThread(() -> {
                document_container.removeAllViews();

                for (Document document : documents) {
                    addCard(
                            document_container,
                            R.drawable.icon_document,
                            document.identifier,
                            document.document_name,
                            document.date
                    );
                }
            });
        });
    }

    private void encodeAndSaveFile(Uri uri) {

        databaseExecutor.execute(() -> {
            try {
                String encodedData = cryptographic.encodeFile(context, uri);
                String date = "";

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
                }

                Document document = new Document(
                        pendingIdentifier,
                        pendingFilename,
                        encodedData,
                        date,
                        pendingDescription
                );

                db.documentDao().insert(document);

                requireActivity().runOnUiThread(() -> {
                    loadDocuments();
                    Toast.makeText(context, "Document added", Toast.LENGTH_SHORT).show();
                });


            } catch (Exception e) {
                requireActivity().runOnUiThread(() -> {
                    Toast.makeText(context, "Failed to save document" , Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void deleteDocument(String identifier) {
        databaseExecutor.execute(() -> {
            db.documentDao().deleteDocument(identifier);
            requireActivity().runOnUiThread(() -> {
                loadDocuments();
                Toast.makeText(context, "Document deleted", Toast.LENGTH_SHORT).show();
            });
        });
    }

    public static String generateIdentifier() {

        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ" + "abcdefghijklmnopqrstuvwxyz" + "0123456789";

        int length = 7;

        SecureRandom random = new SecureRandom();
        StringBuilder identifier = new StringBuilder(length);

        for (int i = 0; i < length; i++) {
            int index = random.nextInt(characters.length());
            identifier.append(characters.charAt(index));
        }

        DateTimeFormatter formatter = null;
        String currentDateTime = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            formatter = DateTimeFormatter.ofPattern("ddMMyyyyHHmmss");
            currentDateTime = LocalDateTime.now().format(formatter);
        }

        return identifier.toString() + "-" + currentDateTime;
    }
}