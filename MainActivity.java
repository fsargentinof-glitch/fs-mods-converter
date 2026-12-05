package com.fsmods.converter;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.*;
import android.graphics.Typeface;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.*;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

public class MainActivity extends Activity {
    private static final int PICK_ZIP = 1001, SAVE_ZIP = 1002;
    private Uri selectedZip;
    private String report = "";
    private String sourceName = "";
    private Spinner direction;
    private TextView fileLabel, results;
    private Button exportButton;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        buildUi();
    }

    private void buildUi() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(36, 32, 36, 32);
        page.setBackgroundColor(0xFFF4F6F2);

        TextView title = new TextView(this);
        title.setText("FS MODS CONVERTER");
        title.setTextSize(25);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(0xFF245C32);
        page.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Asistente de mods para Farming Simulator");
        subtitle.setTextSize(14);
        subtitle.setTextColor(0xFF555555);
        page.addView(subtitle);

        TextView label = new TextView(this);
        label.setText("\\nDirección de conversión");
        label.setTextSize(16);
        label.setTypeface(null, Typeface.BOLD);
        page.addView(label);

        direction = new Spinner(this);
        String[] options = {"FS22 → FS19", "FS19 → FS20"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options);
        direction.setAdapter(adapter);
        page.addView(direction);

        Button choose = new Button(this);
        choose.setText("1. Elegir mod ZIP");
        choose.setOnClickListener(v -> chooseZip());
        page.addView(choose);

        fileLabel = new TextView(this);
        fileLabel.setText("Todavía no seleccionaste ningún archivo.");
        fileLabel.setTextSize(13);
        fileLabel.setPadding(0, 12, 0, 12);
        page.addView(fileLabel);

        Button analyze = new Button(this);
        analyze.setText("2. Revisar mod");
        analyze.setOnClickListener(v -> analyzeZip());
        page.addView(analyze);

        results = new TextView(this);
        results.setText("El informe aparecerá aquí.");
        results.setTextSize(14);
        results.setTextColor(0xFF222222);
        results.setPadding(0, 18, 0, 18);
        page.addView(results);

        exportButton = new Button(this);
        exportButton.setText("3. Guardar copia ZIP + informe");
        exportButton.setEnabled(false);
        exportButton.setOnClickListener(v -> saveZip());
        page.addView(exportButton);

        TextView note = new TextView(this);
        note.setText("\\nIMPORTANTE: esta primera versión revisa ZIP y XML y genera un informe. Todavía no modifica automáticamente los sistemas internos del mod. Una conversión real requiere reglas específicas para cada vehículo, XML, scripts y modelo 3D.");
        note.setTextSize(12);
        note.setTextColor(0xFF8A4B00);
        page.addView(note);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private void chooseZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        startActivityForResult(i, PICK_ZIP);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        if (requestCode == PICK_ZIP) {
            selectedZip = data.getData();
            sourceName = selectedZip.getLastPathSegment();
            fileLabel.setText("Archivo seleccionado:\\n" + sourceName);
            report = "";
            exportButton.setEnabled(false);
            results.setText("Presioná «Revisar mod» para analizarlo.");
        } else if (requestCode == SAVE_ZIP) {
            writeCopy(data.getData());
        }
    }

    private void analyzeZip() {
        if (selectedZip == null) {
            results.setText("Primero elegí un archivo ZIP.");
            return;
        }
        int xmlCount = 0, validXml = 0, invalidXml = 0, ddsCount = 0;
        String descVersion = "No encontrado";
        ArrayList<String> warnings = new ArrayList<>();
        try (InputStream raw = getContentResolver().openInputStream(selectedZip);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) continue;
                String name = entry.getName();
                byte[] bytes = readAll(zis);
                String lower = name.toLowerCase(Locale.ROOT);
                if (lower.endsWith(".dds")) ddsCount++;
                if (lower.endsWith(".xml")) {
                    xmlCount++;
                    try {
                        Document doc = parseXml(bytes);
                        validXml++;
                        if (lower.equals("moddesc.xml")) {
                            if (doc.getDocumentElement().hasAttribute("descVersion"))
                                descVersion = doc.getDocumentElement().getAttribute("descVersion");
                        }
                    } catch (Exception ex) {
                        invalidXml++;
                        warnings.add("XML con error: " + name);
                    }
                }
            }
            String target = direction.getSelectedItem().toString();
            StringBuilder sb = new StringBuilder();
            sb.append("ANÁLISIS DEL MOD\\n");
            sb.append("Destino elegido: ").append(target).append("\\n");
            sb.append("XML encontrados: ").append(xmlCount).append("\\n");
            sb.append("XML legibles: ").append(validXml).append("\\n");
            sb.append("XML con errores de lectura: ").append(invalidXml).append("\\n");
            sb.append("Texturas DDS: ").append(ddsCount).append("\\n");
            sb.append("descVersion actual: ").append(descVersion).append("\\n\\n");
            if (invalidXml > 0) sb.append("ATENCIÓN: hay XML que no se pudieron leer.\\n");
            else sb.append("Los XML revisados están bien formados.\\n");
            if (ddsCount > 0) sb.append("Hay texturas DDS; esta versión todavía no las convierte.\\n");
            sb.append("\\nEste análisis NO confirma compatibilidad con el juego destino. No alcanza con cambiar descVersion: pueden existir funciones, atributos, scripts, materiales o modelos incompatibles.\\n");
            for (String w : warnings) sb.append("\\n- ").append(w);
            report = sb.toString();
            results.setText(report);
            exportButton.setEnabled(true);
        } catch (Exception e) {
            results.setText("No se pudo leer el ZIP: " + e.getMessage());
        }
    }

    private Document parseXml(byte[] data) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setXIncludeAware(false);
        f.setExpandEntityReferences(false);
        DocumentBuilder b = f.newDocumentBuilder();
        return b.parse(new InputSource(new ByteArrayInputStream(data)));
    }

    private byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        return out.toByteArray();
    }

    private void saveZip() {
        if (selectedZip == null || report.isEmpty()) return;
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/zip");
        i.putExtra(Intent.EXTRA_TITLE, "mod_revisado_con_informe.zip");
        startActivityForResult(i, SAVE_ZIP);
    }

    private void writeCopy(Uri destination) {
        try (InputStream raw = getContentResolver().openInputStream(selectedZip);
             ZipInputStream zis = new ZipInputStream(new BufferedInputStream(raw));
             OutputStream out = getContentResolver().openOutputStream(destination);
             ZipOutputStream zos = new ZipOutputStream(new BufferedOutputStream(out))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().equals("META-INF/fs_mods_converter_informe.txt")) continue;
                ZipEntry copy = new ZipEntry(entry.getName());
                if (entry.getTime() > 0) copy.setTime(entry.getTime());
                zos.putNextEntry(copy);
                int n;
                while ((n = zis.read(buffer)) != -1) zos.write(buffer, 0, n);
                zos.closeEntry();
            }
            zos.putNextEntry(new ZipEntry("META-INF/fs_mods_converter_informe.txt"));
            zos.write(report.getBytes("UTF-8"));
            zos.closeEntry();
            zos.finish();
            results.setText(report + "\\n\\nCopia guardada. El ZIP original no se modificó.");
        } catch (Exception e) {
            results.setText("No se pudo guardar la copia: " + e.getMessage());
        }
    }
}
