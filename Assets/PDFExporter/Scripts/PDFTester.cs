using UnityEngine;

public class PDFTester : MonoBehaviour
{
    // Example Json Data to Fill
    public string JsonData = @"
    {
      ""header"": {
        ""logo"": ""Images/sbs_logo.png"",
        ""company"": {
          ""name"": ""SBS Transit"",
          ""address"": ""123 Business Street"",
          ""city"": ""Singapore 123456"",
          ""phone"": ""+65 1234 5678"",
          ""email"": ""contact@sbs.com""
        },
        ""generatedDate"": ""2026-03-24""
      },
      ""title"": ""Class Management Report"",
      ""sections"": [
        {
          ""type"": ""table"",
          ""title"": ""Trainee Performance"",
          ""columns"": [
            { ""key"": ""id"", ""label"": ""ID"", ""width"": 40, ""align"" : ""center"" },
            { ""key"": ""name"", ""label"": ""Name"", ""width"": ""auto"", ""align"" : ""center"" },
            { ""key"": ""course"", ""label"": ""Course"", ""width"": ""auto"", ""align"" : ""center"" },
            { ""key"": ""score"", ""label"": ""Score"", ""width"": 60, ""align"" : ""center"" }
          ],
          ""rows"": [
            { ""id"": 1, ""name"": ""Trainee Name 1"", ""course"": ""Train System 101"", ""score"": 85 },
            { ""id"": 2, ""name"": ""Trainee Name 2"", ""course"": ""Train System 101"", ""score"": 90 },
            { ""id"": 3, ""name"": ""Trainee Name 3"", ""course"": ""Train System 101"", ""score"": 70 },
            { ""id"": 4, ""name"": ""Trainee Name 4"", ""course"": ""Train System 101"", ""score"": 95 }
          ]
        }
      ]
    }";


    public void ExportPDF()
    {
        PDFExportManager.Export(JsonData);
    }
}