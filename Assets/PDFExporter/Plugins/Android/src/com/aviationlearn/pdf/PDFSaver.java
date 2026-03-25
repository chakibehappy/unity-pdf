package com.aviationlearn.pdf;

import android.content.ContentValues;
import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.widget.Toast;

import java.io.InputStream;
import java.io.OutputStream;
import org.json.*;
import java.util.*;

public class PDFSaver {

    public static String createPDF(Context context, String fileName, String jsonData) {
        try {
            JSONObject report = new JSONObject(jsonData);
            JSONObject header = report.getJSONObject("header");
            JSONArray sections = report.getJSONArray("sections");

            JSONObject tableSection = sections.getJSONObject(0);
            JSONArray columns = tableSection.getJSONArray("columns");
            JSONArray rows = tableSection.getJSONArray("rows");

            PdfDocument document = new PdfDocument();
            PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create();

            int startX = 50;
            int endX = 545;
            int tableWidth = endX - startX;

            int colCount = columns.length();
            int[] colX = new int[colCount + 1];

            // ===== COLUMN WIDTH CALC =====
            int fixedWidth = 0;
            int autoCount = 0;

            for (int i = 0; i < colCount; i++) {
                Object w = columns.getJSONObject(i).get("width");
                if (w instanceof Integer) fixedWidth += (int) w;
                else autoCount++;
            }

            int remainingWidth = tableWidth - fixedWidth;
            int autoWidth = autoCount > 0 ? remainingWidth / autoCount : 0;

            int currentX = startX;
            for (int i = 0; i < colCount; i++) {
                colX[i] = currentX;

                Object w = columns.getJSONObject(i).get("width");
                int width = (w instanceof Integer) ? (int) w : autoWidth;

                currentX += width;
            }
            colX[colCount] = endX;

            // ===== PAGINATION =====
            int itemsPerPage = 20;
            int totalItems = rows.length();
            int totalPages = (int) Math.ceil((double) totalItems / itemsPerPage);

            int currentItemIndex = 0;

            for (int p = 1; p <= totalPages; p++) {

                PdfDocument.Page page = document.startPage(pageInfo);
                Canvas canvas = page.getCanvas();
                Paint paint = new Paint();
                paint.setAntiAlias(true);

                // ===== HEADER =====
                drawHeader(context, canvas, paint, header, report.getString("title"));

                int y = 240;

                if (p == 1) {
                    // ===== TABLE SECTION TITLE =====
                    try {
                        String sectionTitle = tableSection.optString("title", "");

                        if (!sectionTitle.isEmpty()) {
                            paint.setColor(Color.BLACK);
                            paint.setTextSize(12);
                            paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));

                            canvas.drawText(sectionTitle, startX, y - 10, paint);
                        }
                    } catch (Exception ignored) {}
                }
                else {
                    y = 220;
                }

                int tableTop = y;

                // ===== TABLE HEADER =====
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.rgb(240, 240, 240));
                canvas.drawRect(startX, y, endX, y + 25, paint);

                paint.setColor(Color.BLACK);
                paint.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
                paint.setTextSize(10);

                for (int i = 0; i < colCount; i++) {
                    JSONObject col = columns.getJSONObject(i);
                    String label = col.getString("label");
                    drawAlignedText(canvas, paint, label, colX[i], colX[i + 1], y + 17, "center");
                }

                // vertical lines header
                paint.setColor(Color.LTGRAY);
                for (int x : colX) {
                    canvas.drawLine(x, y, x, y + 25, paint);
                }

                y += 25;
                paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));

                // ===== ROWS =====
                for (int i = 0; i < itemsPerPage && currentItemIndex < totalItems; i++) {

                    JSONObject row = rows.getJSONObject(currentItemIndex);

                    List<List<String>> wrappedRow = new ArrayList<>();
                    int maxLines = 1;

                    // wrap all cells
                    for (int j = 0; j < colCount; j++) {
                        String key = columns.getJSONObject(j).getString("key");
                        String value = row.optString(key, "");

                        float colWidth = colX[j + 1] - colX[j] - 10;
                        List<String> lines = wrapText(value, colWidth, paint);

                        wrappedRow.add(lines);
                        if (lines.size() > maxLines) maxLines = lines.size();
                    }

                    int rowHeight = maxLines * 14 + 10;

                    // background
                    if (currentItemIndex % 2 != 0) {
                        paint.setStyle(Paint.Style.FILL);
                        paint.setColor(Color.rgb(248, 248, 248));
                        canvas.drawRect(startX, y, endX, y + rowHeight, paint);
                    }

                    // draw text
                    paint.setColor(Color.BLACK);

                    for (int j = 0; j < colCount; j++) {
                        JSONObject col = columns.getJSONObject(j);
                        String align = col.optString("align", "center");

                        List<String> lines = wrappedRow.get(j);

                        for (int lineIndex = 0; lineIndex < lines.size(); lineIndex++) {
                            float textY = y + 15 + (lineIndex * 14);

                            drawAlignedText(
                                    canvas,
                                    paint,
                                    lines.get(lineIndex),
                                    colX[j],
                                    colX[j + 1],
                                    textY,
                                    align
                            );
                        }
                    }

                    // vertical lines
                    paint.setColor(Color.LTGRAY);
                    for (int x : colX) {
                        canvas.drawLine(x, y, x, y + rowHeight, paint);
                    }

                    y += rowHeight;
                    currentItemIndex++;
                }

                // outer border
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.GRAY);
                paint.setStrokeWidth(1f);
                canvas.drawRect(startX, tableTop, endX, y, paint);

                // footer
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.BLACK);
                paint.setTextSize(9);

                String footer = "Page " + p + " of " + totalPages;
                canvas.drawText(footer, (595 - paint.measureText(footer)) / 2, 820, paint);

                document.finishPage(page);
            }

            return saveToMediaStore(context, document, fileName);

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    // ===== TEXT WRAP =====
    private static List<String> wrapText(String text, float maxWidth, Paint paint) {
        List<String> lines = new ArrayList<>();
        if (text == null) {
            lines.add("");
            return lines;
        }

        String[] words = text.split(" ");
        StringBuilder current = new StringBuilder();

        for (String word : words) {
            String test = current.length() == 0 ? word : current + " " + word;

            if (paint.measureText(test) <= maxWidth) {
                current = new StringBuilder(test);
            } else {
                lines.add(current.toString());
                current = new StringBuilder(word);
            }
        }

        lines.add(current.toString());
        return lines;
    }

    // ===== ALIGN TEXT =====
    private static void drawAlignedText(Canvas canvas, Paint paint, String text,
                                        float left, float right, float y, String align) {

        float textWidth = paint.measureText(text);
        float x;

        switch (align) {
            case "right":
                x = right - textWidth - 5;
                break;
            case "center":
                x = left + (right - left - textWidth) / 2;
                break;
            default:
                x = left + 5;
                break;
        }

        canvas.drawText(text, x, y, paint);
    }

    // ===== HEADER =====
    private static void drawHeader(Context context, Canvas canvas, Paint paint, JSONObject header, String title) {
        try {
            AssetManager assetManager = context.getAssets();
            InputStream is = assetManager.open("Images/sbs_logo.png");
            Bitmap bitmap = BitmapFactory.decodeStream(is);
            RectF dstRect = new RectF(50, 40, 50 + (bitmap.getWidth() * 60f / bitmap.getHeight()), 100);
            canvas.drawBitmap(bitmap, null, dstRect, null);
        } catch (Exception e) {
            try {
                String name = header.getJSONObject("company").getString("name");
                paint.setColor(Color.RED);
                paint.setTextSize(22);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                canvas.drawText(name, 50, 80, paint);
            } catch (Exception ignored) {}
        }

        try {
            JSONObject company = header.getJSONObject("company");

            paint.setColor(Color.BLACK);
            paint.setTextSize(10);

            String[] info = {
                    company.getString("name"),
                    company.getString("address"),
                    company.getString("city"),
                    company.getString("phone"),
                    company.getString("email")
            };

            int y = 50;
            for (String line : info) {
                canvas.drawText(line, 545 - paint.measureText(line), y, paint);
                y += 14;
            }

        } catch (Exception ignored) {}

        paint.setStrokeWidth(1f);
        canvas.drawLine(50, 130, 545, 130, paint);

        paint.setTextSize(18);
        canvas.drawText(title, (595 - paint.measureText(title)) / 2, 165, paint);

        try {
            String date = header.getString("generatedDate");
            paint.setTextSize(10);
            canvas.drawText("Generated Date: " + date,
                    545 - paint.measureText("Generated Date: " + date), 190, paint);
        } catch (Exception ignored) {}

        canvas.drawLine(50, 205, 545, 205, paint);
    }

    // ===== SAVE + TOAST =====
    private static String saveToMediaStore(Context context, PdfDocument document, String fileName) throws Exception {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            values.put(MediaStore.Downloads.IS_PENDING, 1);

        Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
        Uri fileUri = context.getContentResolver().insert(collection, values);

        OutputStream out = context.getContentResolver().openOutputStream(fileUri);
        document.writeTo(out);
        document.close();
        out.close();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            context.getContentResolver().update(fileUri, values, null, null);
        }

        String result = "Saved: " + fileUri.toString();
        if (context instanceof android.app.Activity) {
            ((android.app.Activity) context).runOnUiThread(() ->
                    Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            );
        } else {
            new android.os.Handler(android.os.Looper.getMainLooper()).post(() ->
                    Toast.makeText(context, result, Toast.LENGTH_LONG).show()
            );
        }

        return result;
    }
}