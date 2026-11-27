package com.white_vault.app;

import android.content.Context;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;
import com.white_vault.app.data_base.DataBase;
import com.white_vault.app.data_base.DataBaseOperator;
import com.white_vault.app.data_base.Document;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DocumentsFragment extends Fragment {

    Context context;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    LinearLayout document_container;
    ImageButton add_button;
    DataBase db = DataBaseOperator.getDatabase();


    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_documents, container, false);

        document_container = view.findViewById(R.id.document_container);
        add_button = view.findViewById(R.id.add_document);

        context = getContext();

        loadDocuments();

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

    private void loadDocuments() {

        databaseExecutor.execute(() -> {
            List<Document> documents = db.documentDao().getAllDocuments();
            requireActivity().runOnUiThread(() -> {
                document_container.removeAllViews();

                for (Document document : documents) {
                    addCard(
                            document_container,
                            R.drawable.icon_key,
                            document.identifier,
                            document.document_name,
                            document.date
                    );
                }
            });
        });
    }
}