using System.Globalization;

public class PDFExportManager
{
    public static void Export(string JsonData)
    {
#if UNITY_EDITOR
        string path = FilePicker.SaveEditor();
        if (!string.IsNullOrEmpty(path))
            PDFGenerator.SaveToFile(path, JsonData);

#elif UNITY_STANDALONE_WIN
        string path = FilePicker.SaveWindows();
        if (!string.IsNullOrEmpty(path))
            PDFGenerator.SaveToFile(path, JsonData);

#elif UNITY_ANDROID
        AndroidPDFSaver.CreatePDF("report.pdf", JsonData);
#endif
    }
}