import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class FormulaDocxGenerator {
    public static void main(String[] args) throws Exception {
        Path output = Path.of("AgriTwinZM_Formula_Review_and_Calculations.docx");
        Files.deleteIfExists(output);

        List<String> lines = buildLines();
        String documentXml = buildDocumentXml(lines);
        String created = Instant.now().toString();

        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(output), StandardCharsets.UTF_8)) {
            writeEntry(zip, "[Content_Types].xml", contentTypesXml());
            writeEntry(zip, "_rels/.rels", rootRelationshipsXml());
            writeEntry(zip, "word/document.xml", documentXml);
            writeEntry(zip, "word/_rels/document.xml.rels", documentRelationshipsXml());
            writeEntry(zip, "docProps/core.xml", coreXml(created));
            writeEntry(zip, "docProps/app.xml", appXml());
        }

        System.out.println("Created " + output.toAbsolutePath());
    }

    private static void writeEntry(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String buildDocumentXml(List<String> lines) {
        StringBuilder body = new StringBuilder();
        for (String line : lines) {
            if (line.isEmpty()) {
                body.append("<w:p/>");
            } else {
                body.append("<w:p><w:r><w:t xml:space=\"preserve\">")
                    .append(escapeXml(line))
                    .append("</w:t></w:r></w:p>");
            }
        }
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                """ + body + """
                    <w:sectPr>
                      <w:pgSz w:w="12240" w:h="15840"/>
                      <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/>
                    </w:sectPr>
                  </w:body>
                </w:document>
                """;
    }

    private static String contentTypesXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                  <Override PartName="/docProps/core.xml" ContentType="application/vnd.openxmlformats-package.core-properties+xml"/>
                  <Override PartName="/docProps/app.xml" ContentType="application/vnd.openxmlformats-officedocument.extended-properties+xml"/>
                </Types>
                """;
    }

    private static String rootRelationshipsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/package/2006/relationships/metadata/core-properties" Target="docProps/core.xml"/>
                  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/extended-properties" Target="docProps/app.xml"/>
                </Relationships>
                """;
    }

    private static String documentRelationshipsXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"/>
                """;
    }

    private static String coreXml(String timestamp) {
        return
                "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n" +
                "<cp:coreProperties xmlns:cp=\"http://schemas.openxmlformats.org/package/2006/metadata/core-properties\"\n" +
                "                   xmlns:dc=\"http://purl.org/dc/elements/1.1/\"\n" +
                "                   xmlns:dcterms=\"http://purl.org/dc/terms/\"\n" +
                "                   xmlns:dcmitype=\"http://purl.org/dc/dcmitype/\"\n" +
                "                   xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">\n" +
                "  <dc:title>AgriTwinZM Formula Inventory</dc:title>\n" +
                "  <dc:creator>Codex</dc:creator>\n" +
                "  <cp:lastModifiedBy>Codex</cp:lastModifiedBy>\n" +
                "  <dcterms:created xsi:type=\"dcterms:W3CDTF\">" + timestamp + "</dcterms:created>\n" +
                "  <dcterms:modified xsi:type=\"dcterms:W3CDTF\">" + timestamp + "</dcterms:modified>\n" +
                "</cp:coreProperties>\n";
    }

    private static String appXml() {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Properties xmlns="http://schemas.openxmlformats.org/officeDocument/2006/extended-properties"
                            xmlns:vt="http://schemas.openxmlformats.org/officeDocument/2006/docPropsVTypes">
                  <Application>Microsoft Office Word</Application>
                </Properties>
                """;
    }

    private static String escapeXml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private static List<String> buildLines() {
        List<String> lines = new ArrayList<>();
        lines.add("AgriTwin-ZM Formula Review and Calculation Inventory");
        lines.add("");
        lines.add("Overall judgment");
        lines.add("Reasonable for a student prototype: YES.");
        lines.add("Scientifically or economically rigorous for real-world planning: NO, not fully.");
        lines.add("");
        lines.add("The formulas are mostly simple, consistent, and suitable for demonstrating the assignment requirements. They are good enough for a classroom digital simulation platform because they are transparent, easy to explain, and internally consistent across the app.");
        lines.add("");
        lines.add("The main limitations are:");
        lines.add("1. Price response is very simplified. It uses fixed percentage steps rather than real market elasticity or historical market data.");
        lines.add("2. Tomato waste combines spoilage before sale and unsold surplus into one waste figure, which is reasonable for a prototype but blends two different concepts.");
        lines.add("3. Food security scoring is a weighted heuristic, not a validated food security model.");
        lines.add("4. Policy thresholds are fixed rule-based values, which is fine for if-else policy simulation but not a full policy model.");
        lines.add("5. Some scenario screens use extra illustrative calculations that are useful for demonstration but are not the core engine.");
        lines.add("");
        lines.add("Verdict by formula group");
        lines.add("- Supply, surplus, shortage: reasonable and standard.");
        lines.add("- Revenue formulas: reasonable for a simple simulator.");
        lines.add("- Storage loss and spoilage: reasonable simplified assumptions.");
        lines.add("- Nutritional retention: reasonable as a simple decay model.");
        lines.add("- Price fluctuation formulas: reasonable for demonstration, but very simplified.");
        lines.add("- Food security formula: reasonable as a classroom indicator, not as a real policy-grade metric.");
        lines.add("- Policy constraints: reasonable for assignment use because they are explicit if-else rules.");
        lines.add("");
        lines.add("Full calculation inventory");
        lines.add("");
        lines.add("A. Core maize market calculations");
        lines.add("1. Maize supply = maize production volume");
        lines.add("2. Maize surplus = max(0, supply - demand)");
        lines.add("3. Maize shortage = max(0, demand - supply)");
        lines.add("4. Maize waste = max(0, surplus - storage capacity)");
        lines.add("5. Maize revenue = min(supply, demand) x maize price");
        lines.add("6. Maize oversupply ratio = surplus / max(supply, 1)");
        lines.add("7. Maize price drop = min(oversupply ratio x 0.10, 0.25)");
        lines.add("8. New maize price under oversupply = old price x (1 - price drop)");
        lines.add("9. Maize shortage ratio = shortage / max(demand, 1)");
        lines.add("10. Maize price rise = min(shortage ratio x 0.10, 0.25)");
        lines.add("11. New maize price under shortage = old price x (1 + price rise)");
        lines.add("12. Final maize price = clamp(new price, 1800, 5000)");
        lines.add("13. Maize price change percent = ((new price - old price) / old price) x 100");
        lines.add("");
        lines.add("B. Core tomato market calculations");
        lines.add("14. Tomato demand in tons = demand in crates x 20 / 1000");
        lines.add("15. Tomato available supply = production after spoilage simulation");
        lines.add("16. Tomato spoilage loss = max(0, original supply - available supply)");
        lines.add("17. Tomato surplus = max(0, available supply - demand in tons)");
        lines.add("18. Tomato shortage = max(0, demand in tons - available supply)");
        lines.add("19. Tomato market waste = surplus");
        lines.add("20. Tomato total waste = spoilage loss + market waste");
        lines.add("21. Tomato sold quantity in tons = min(available supply, demand in tons)");
        lines.add("22. Tomato crates sold = (sold tons x 1000) / 20");
        lines.add("23. Tomato revenue = crates sold x tomato price");
        lines.add("24. Tomato oversupply ratio = surplus / max(available supply, 1)");
        lines.add("25. Tomato price drop = min(oversupply ratio x 0.15, 0.25)");
        lines.add("26. New tomato price under oversupply = old price x (1 - price drop)");
        lines.add("27. Tomato shortage ratio = shortage / max(demand in tons, 1)");
        lines.add("28. Tomato price rise = min(shortage ratio x 0.15, 0.25)");
        lines.add("29. New tomato price under shortage = old price x (1 + price rise)");
        lines.add("30. Final tomato price = clamp(new price, 80, 400)");
        lines.add("31. Tomato price change percent = ((new price - old price) / old price) x 100");
        lines.add("");
        lines.add("C. Maize storage-loss calculations");
        lines.add("32. Effective maize loss percent = monthly loss percent");
        lines.add("33. If maize moisture > 14.5, effective maize loss percent = monthly loss percent + ((moisture - 14.5) x 1.5)");
        lines.add("34. Remaining maize after each month = current remaining maize - (current remaining maize x effective loss percent / 100)");
        lines.add("35. Maize storage breakdown uses the same compound monthly loss repeatedly across the requested number of months");
        lines.add("");
        lines.add("D. Tomato spoilage calculations");
        lines.add("36. If storage type = cold, effective spoilage percent = spoilage rate x 0.4");
        lines.add("37. If storage type = open, effective spoilage percent = spoilage rate");
        lines.add("38. If storage is open and temperature > 30 C, effective spoilage percent increases by (temperature - 30) x 0.5");
        lines.add("39. Remaining tomatoes after each day = current remaining tomatoes - (current remaining tomatoes x effective spoilage percent / 100)");
        lines.add("40. If days > shelf life, simulated available tomatoes = 0");
        lines.add("41. Tomato spoilage breakdown repeats the same compound spoilage logic day by day until the selected day or shelf-life limit");
        lines.add("");
        lines.add("E. Nutrition calculations");
        lines.add("42. If storage is cold, vitamin C loss per day = 4 percent");
        lines.add("43. If storage is open, vitamin C loss per day = 11 percent");
        lines.add("44. Remaining nutrition after each day = current nutrition - (current nutrition x daily vitamin C loss / 100)");
        lines.add("45. Nutrition retention cannot go below 0");
        lines.add("");
        lines.add("F. Food security calculations");
        lines.add("46. Maize coverage = 1 - (maize shortage / max(maize demand, 1))");
        lines.add("47. Tomato demand in tons for security scoring = tomato demand in crates x 20 / 1000");
        lines.add("48. Tomato coverage = 1 - (tomato shortage / max(tomato demand in tons, 1))");
        lines.add("49. Reserve ratio = maize stock after loss / max(FRA reserve threshold, 1)");
        lines.add("50. Combined waste ratio = (maize waste + tomato waste) / max(maize supply + tomato supply, 1)");
        lines.add("51. Nutrition ratio = nutrition retention / 100");
        lines.add("52. Food security score = clamp01(maize coverage) x 40 + clamp01(tomato coverage) x 20 + clamp01(reserve ratio) x 20 + clamp01(1 - combined waste ratio) x 10 + clamp01(nutrition ratio) x 10");
        lines.add("53. Final food security score = clamp(score, 0, 100)");
        lines.add("");
        lines.add("G. Estimated food security before live simulation");
        lines.add("54. Reserve ratio = maize current stock / max(FRA reserve threshold, 1)");
        lines.add("55. Maize storage health = 1.0 if moisture <= 14.5, else 0.5");
        lines.add("56. Tomato storage health = 1.0 if cold storage, else 0.6");
        lines.add("57. If tomato spoilage rate > 8, tomato storage health decreases by 0.2");
        lines.add("58. If tomato temperature > 30 C, tomato storage health decreases by 0.2");
        lines.add("59. Estimated food security score = clamp01(reserve ratio) x 40 + clamp01(maize storage health) x 30 + clamp01(tomato storage health) x 30");
        lines.add("60. Final estimated score = clamp(score, 0, 100)");
        lines.add("");
        lines.add("H. Forecast calculations");
        lines.add("61. Forecast maize demand = average of last N maize demand values");
        lines.add("62. Forecast tomato demand = average of last N tomato demand values");
        lines.add("63. Moving average = sum of last N values / N");
        lines.add("64. If there are fewer than N historical values, forecast = -1");
        lines.add("");
        lines.add("I. Simulation workflow calculations in AgriTwinZM");
        lines.add("65. Scenario maize production = current maize production x yield multiplier");
        lines.add("66. Scenario tomato production = current tomato production x yield multiplier");
        lines.add("67. Adjusted maize price = engine maize price x price multiplier");
        lines.add("68. Adjusted tomato price = engine tomato price x price multiplier");
        lines.add("69. Sold maize tons = min(maize supply, maize demand)");
        lines.add("70. Sold tomato tons = min(tomato supply, tomato demand in tons)");
        lines.add("71. Adjusted maize revenue = sold maize tons x adjusted maize price");
        lines.add("72. Adjusted tomato revenue = crates from sold tomato tons x adjusted tomato price");
        lines.add("73. Combined revenue = adjusted maize revenue + adjusted tomato revenue");
        lines.add("74. Sold maize quantity for reserve calculation = min(production, max(demand, 0))");
        lines.add("75. Remaining maize before loss = max(0, production - sold quantity)");
        lines.add("76. Reserve after demand and loss = remaining before loss - (remaining before loss x effective loss / 100)");
        lines.add("77. Maize balance = maize surplus - maize shortage");
        lines.add("78. Tomato spoilage rate for policy snapshot = tomato waste / max(tomato supply, 1)");
        lines.add("");
        lines.add("J. Policy calculations and thresholds");
        lines.add("79. FRA reserve threshold = 500");
        lines.add("80. FRA critical threshold = 200");
        lines.add("81. Export restriction threshold constant = 1000");
        lines.add("82. Low reserve if FRA reserve < 500");
        lines.add("83. Critical reserve if FRA reserve < 500 x 0.4 = 200");
        lines.add("84. Shortage pressure if maize balance < 0");
        lines.add("85. Strong surplus if maize balance > 1000");
        lines.add("86. High tomato spoilage if tomato spoilage rate > 0.25");
        lines.add("87. Storage late if tomato days to market > max storage days");
        lines.add("88. Storage near limit if tomato days to market >= max(1, max storage days - 1)");
        lines.add("89. Export allowance shown in policy UI = surplus x 0.6 when export is partial");
        lines.add("");
        lines.add("K. FRA and moisture classification rules");
        lines.add("90. FRA status = CRITICAL if stock < 200");
        lines.add("91. FRA status = BELOW THRESHOLD if stock < 500");
        lines.add("92. FRA status = ADEQUATE if stock < 750");
        lines.add("93. FRA status = SURPLUS otherwise");
        lines.add("94. Moisture status = OPTIMAL if moisture <= 13.5");
        lines.add("95. Moisture status = ELEVATED if moisture <= 14.5");
        lines.add("96. Moisture status = DANGEROUS otherwise");
        lines.add("97. Food security label = FOOD SECURE if score >= 85");
        lines.add("98. Food security label = MODERATELY SECURE if score >= 70");
        lines.add("99. Food security label = AT RISK if score >= 50");
        lines.add("100. Food security label = CRITICAL otherwise");
        lines.add("");
        lines.add("L. Reporting and chart calculations");
        lines.add("101. Total production in reporting dashboard = total maize supply history + total tomato supply history");
        lines.add("102. Total waste in reporting dashboard = total maize waste history + total tomato waste history");
        lines.add("103. Total revenue in reporting dashboard = total maize revenue history + total tomato revenue history");
        lines.add("104. Monthly waste shown = latest maize waste + latest tomato waste");
        lines.add("105. Monthly revenue shown = latest combined revenue");
        lines.add("106. Average monthly revenue = total revenue / number of historical months");
        lines.add("107. Average monthly waste = total waste / number of historical months");
        lines.add("108. Waste percentage in report = total waste / total production x 100");
        lines.add("109. Trend percentage = ((current - previous) / previous) x 100 when previous != 0, else 0");
        lines.add("110. Progress bar value = clamp(value / 100, 0, 1)");
        lines.add("");
        lines.add("M. Seasonal helper indices used in UI and scenario support");
        lines.add("111. seasonMaize(month) uses fixed monthly multipliers: 1.10, 1.05, 0.95, 0.90, 1.15, 1.20, 1.25, 1.30, 1.20, 1.10, 1.05, 1.15");
        lines.add("112. seasonTomato(month) uses fixed monthly multipliers: 0.95, 0.90, 1.10, 1.20, 1.30, 1.25, 1.15, 1.10, 1.00, 0.95, 0.90, 0.95");
        lines.add("");
        lines.add("N. Scenario-screen calculations (extra demonstrative calculations)");
        lines.add("113. Drought reduced maize production = current production x (1 - reduction percent / 100)");
        lines.add("114. Drought maize price impact = min(current price x (1 + reduction percent/100 x 1.5), price ceiling)");
        lines.add("115. Drought stock impact = current stock - (original production - reduced production)");
        lines.add("116. Drought revenue loss estimate = (original production - reduced production) x current maize price");
        lines.add("117. Bumper harvest increased production = current production x (1 + increase percent / 100)");
        lines.add("118. Bumper harvest price impact = max(current price x (1 - increase percent/100 x 0.6), price floor)");
        lines.add("119. Bumper harvest overflow = max(0, increased production - storage capacity)");
        lines.add("120. Bumper harvest extra revenue estimate = (increased production - original production) x projected price");
        lines.add("121. Cold storage comparison iteratively compounds open spoilage and cold spoilage over selected days");
        lines.add("122. Cold storage value saved = cold storage revenue - open storage revenue");
        lines.add("");
        lines.add("Files reviewed for these formulas");
        lines.add("- SupplyDemandEngine.java");
        lines.add("- Maize.java");
        lines.add("- Tomato.java");
        lines.add("- PolicyEngine.java");
        lines.add("- AgriTwinZM.java");
        lines.add("- SimulationDataManager.java");
        lines.add("");
        lines.add("Final conclusion");
        lines.add("The formulas are generally reasonable for an academic prototype because they are simple, traceable, and consistent with the assignment brief. They should be described as simplified simulation formulas rather than real-world predictive models.");
        return lines;
    }
}
