#if UNITY_EDITOR
using UnityEditor;
#endif

using System.IO;
using SFB;

public static class FilePicker
{
    public static string SaveEditor()
    {
#if UNITY_EDITOR
        return EditorUtility.SaveFilePanel("Save PDF", "", "report.pdf", "pdf");
#else
        return null;
#endif
    }

    public static string SaveWindows()
    {

#if UNITY_STANDALONE_WIN
        var path = StandaloneFileBrowser.SaveFilePanel(
            "Save PDF",
            "",
            "report",
            "pdf"
        );
        return path;
#else
        return null;
#endif
    }
}