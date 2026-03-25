using UnityEngine;

public class AndroidPDFSaver
{
    public static void CreatePDF(string fileName, string jsonData)
    {
#if UNITY_ANDROID && !UNITY_EDITOR
        using (AndroidJavaClass unityPlayer = new AndroidJavaClass("com.unity3d.player.UnityPlayer"))
        using (AndroidJavaObject context = unityPlayer.GetStatic<AndroidJavaObject>("currentActivity"))
        using (AndroidJavaClass plugin = new AndroidJavaClass("com.aviationlearn.pdf.PDFSaver"))
        {
            string result = plugin.CallStatic<string>("createPDF", context, fileName, jsonData);
            Debug.Log(result);
        }
#endif
    }
}