using QuestPDF.Fluent;
using QuestPDF.Helpers;
using QuestPDF.Infrastructure;
using System.IO;
using UnityEngine;
using Newtonsoft.Json;
using System.Linq;

public class PDFGenerator
{
    static PDFGenerator()
    {
        QuestPDF.Settings.FontDiscoveryPaths.Clear();
        string fontFolder = Path.Combine(Application.streamingAssetsPath, "Fonts");
        QuestPDF.Settings.FontDiscoveryPaths.Add(fontFolder);
    }

    public static PDFReport ParseReport(string json)
    {
        return JsonConvert.DeserializeObject<PDFReport>(json);
    }

    public static byte[] GeneratePDFBytes(string jsonData)
    {
        QuestPDF.Settings.License = LicenseType.Community;

        var report = ParseReport(jsonData);
        var tableSection = report.sections.FirstOrDefault(x => x.type == "table");

        var document = Document.Create(container =>
        {
            container.Page(page =>
            {
                page.Size(PageSizes.A4);
                page.Margin(40);
                page.PageColor(Colors.White);
                page.DefaultTextStyle(x => x.FontSize(11).FontFamily(Fonts.TimesNewRoman));

                // ================= HEADER =================
                page.Header().Column(col =>
                {
                    col.Item().Row(row =>
                    {
                        string logoPath = Path.Combine(Application.streamingAssetsPath, report.header.logo);

                        if (File.Exists(logoPath))
                            row.RelativeItem().Height(70).Image(File.ReadAllBytes(logoPath));
                        else
                            row.RelativeItem().Text(report.header.company.name)
                                .FontSize(22).Bold().FontColor(Colors.Red.Medium);

                        row.RelativeItem().AlignRight().Column(contactCol =>
                        {
                            contactCol.Item().Text(report.header.company.name).SemiBold().FontSize(12).FontFamily(Fonts.SegoeUI);
                            contactCol.Item().Text(report.header.company.address).FontFamily(Fonts.SegoeUI);
                            contactCol.Item().Text(report.header.company.city).FontFamily(Fonts.SegoeUI);
                            contactCol.Item().Text(report.header.company.phone).FontFamily(Fonts.SegoeUI);
                            contactCol.Item().Text(report.header.company.email).FontFamily(Fonts.SegoeUI);
                        });
                    });

                    col.Item().PaddingVertical(15).LineHorizontal(1f).LineColor(Colors.Black);

                    col.Item().AlignCenter().Text(report.title).FontSize(18);

                    col.Item().AlignRight()
                        .Text($"Generated Date: {report.header.generatedDate}")
                        .FontFamily(Fonts.SegoeUI);

                    col.Item().PaddingVertical(15).LineHorizontal(1f).LineColor(Colors.Black);
                });

                // ================= CONTENT =================
                page.Content().Column(col =>
                {
                    if (tableSection == null) return;

                    col.Item().PaddingBottom(10)
                        .Text(tableSection.title)
                        .FontSize(14)
                        .FontFamily(Fonts.SegoeUI);

                    col.Item().Border(0.5f).BorderColor(Colors.Grey.Medium).Table(table =>
                    {
                        // ===== Columns =====
                        table.ColumnsDefinition(columns =>
                        {
                            foreach (var c in tableSection.columns)
                            {
                                if (c.width is long || c.width is int)
                                    columns.ConstantColumn(System.Convert.ToSingle(c.width));
                                else
                                    columns.RelativeColumn();
                            }
                        });

                        // ===== HEADER =====
                        table.Header(header =>
                        {
                            int colIndex = 0;

                            foreach (var colDef in tableSection.columns)
                            {
                                header.Cell().Element(container =>
                                {
                                    var c = container
                                        .Background(Colors.Grey.Lighten4)
                                        .BorderLeft(colIndex == 0 ? 0 : 0.25f)
                                        .BorderColor(Colors.Grey.Medium)
                                        .PaddingVertical(5)
                                        .PaddingHorizontal(5);

                                    return ApplyAlignment(c, "center");
                                })
                                .Text(colDef.label)
                                .FontFamily(Fonts.SegoeUI);

                                colIndex++;
                            }
                        });

                        // ===== ROWS =====
                        int rowIndex = 0;

                        foreach (var row in tableSection.rows)
                        {
                            var bgColor = (rowIndex % 2 == 0)
                                ? Colors.White
                                : Colors.Grey.Lighten5;

                            int colIndex = 0;

                            foreach (var colDef in tableSection.columns)
                            {
                                string value = row.ContainsKey(colDef.key)
                                    ? row[colDef.key]?.ToString()
                                    : "";

                                table.Cell().Element(container =>
                                {
                                    var c = container
                                        .Background(bgColor)
                                        .BorderLeft(colIndex == 0 ? 0 : 0.25f)
                                        .BorderColor(Colors.Grey.Medium)
                                        .PaddingVertical(5)
                                        .PaddingHorizontal(5);

                                    return ApplyAlignment(c, colDef.align);
                                })
                                .Text(value)
                                .FontFamily(Fonts.SegoeUI);

                                colIndex++;
                            }

                            rowIndex++;
                        }
                    });
                });

                // ================= FOOTER =================
                page.Footer().Column(fCol =>
                {
                    fCol.Item().PaddingTop(2).LineHorizontal(0.5f).LineColor(Colors.Grey.Lighten2);

                    fCol.Item().PaddingTop(5).AlignCenter().Text(x =>
                    {
                        x.Span("Page ");
                        x.CurrentPageNumber();
                        x.Span(" of ");
                        x.TotalPages();
                    });
                });
            });
        });

        return document.GeneratePdf();
    }

    // ===== ALIGNMENT HELPER =====
    static IContainer ApplyAlignment(IContainer container, string align)
    {
        return align switch
        {
            "right" => container.AlignRight(),
            "center" => container.AlignCenter(),
            _ => container.AlignLeft()
        };
    }

    public static void SaveToFile(string path, string jsonData)
    {
        var bytes = GeneratePDFBytes(jsonData);

        if (bytes == null || bytes.Length == 0)
        {
            Debug.LogError("PDF generation failed.");
            return;
        }

        File.WriteAllBytes(path, bytes);
        Debug.Log("PDF saved to: " + path);
    }
}