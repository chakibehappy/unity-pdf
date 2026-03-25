using System.Collections.Generic;

[System.Serializable]
public class PDFReport
{
    public Header header;
    public string title;
    public List<Section> sections;
}

[System.Serializable]
public class Header
{
    public string logo;
    public Company company;
    public string generatedDate;
}

[System.Serializable]
public class Company
{
    public string name;
    public string address;
    public string city;
    public string phone;
    public string email;
}

[System.Serializable]
public class Section
{
    public string type;
    public string title;
    public List<Column> columns;
    public List<Dictionary<string, object>> rows;
}

[System.Serializable]
public class Column
{
    public string key;
    public string label;
    public object width; // int OR "auto"
    public string align; // "left", "center", "right"
}