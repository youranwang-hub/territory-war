package territory.analysis;

import territory.account.AccountData.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.text.PDFTextStripper;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/** Java export/read support. OOXML is produced directly as ZIP/XML; PDF uses PDFBox. */
public final class ReportFiles {
    private static final String W="http://schemas.openxmlformats.org/wordprocessingml/2006/main";
    private static final String S="http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private ReportFiles(){}
    private static String xml(String value){return value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    private static void entry(ZipOutputStream zip,String path,String value)throws IOException{entry(zip,path,value.getBytes(StandardCharsets.UTF_8));}
    private static void entry(ZipOutputStream zip,String path,byte[] value)throws IOException{zip.putNextEntry(new ZipEntry(path));zip.write(value);zip.closeEntry();}
    private static byte[] png(BufferedImage image)throws IOException{var bytes=new ByteArrayOutputStream();ImageIO.write(image,"png",bytes);return bytes.toByteArray();}
    private static String paragraph(String text,String style){return "<w:p><w:pPr><w:pStyle w:val='"+style+"'/></w:pPr><w:r><w:t xml:space='preserve'>"+xml(text)+"</w:t></w:r></w:p>";}
    private static String image(int id,int height){
        long cx=5760720,cy=(long)cx*height/1000;
        return "<w:p><w:r><w:drawing><wp:inline><wp:extent cx='"+cx+"' cy='"+cy+"'/><wp:docPr id='"+id+"' name='Battle chart "+id+"'/><a:graphic><a:graphicData uri='http://schemas.openxmlformats.org/drawingml/2006/picture'><pic:pic><pic:nvPicPr><pic:cNvPr id='"+id+"' name='chart.png'/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed='rId"+id+"'/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x='0' y='0'/><a:ext cx='"+cx+"' cy='"+cy+"'/></a:xfrm><a:prstGeom prst='rect'><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>";
    }
    private static String stats(MatchReport r){return (r.map()==null?"旧记录无初始地图；":"地图 "+r.map().version()+"，Seed "+r.map().seed()+"；")+"蓝方 "+r.blueName()+"："+r.blue().area()+" 格，击杀 "+r.blue().kills()+"，死亡 "+r.blue().deaths()+"，圈地 "+r.blue().captures()+"，施法 "+r.blue().casts()+"；橙方 "+r.orangeName()+"："+r.orange().area()+" 格，击杀 "+r.orange().kills()+"，死亡 "+r.orange().deaths()+"，圈地 "+r.orange().captures()+"，施法 "+r.orange().casts();}
    public static void word(Path file,MatchReport r)throws IOException{
        String body=paragraph("领地争夺战 对局战报","Title")+paragraph("对局 "+r.id(),"Normal")+paragraph(r.endedAt()+" · "+r.mode()+" · "+r.reason(),"Normal")+paragraph(stats(r),"Normal")+image(1,360)+image(2,360)+paragraph("热力图计入初始位置与实际到访次数；双方使用共同对数色阶。","Normal")+"<w:p><w:r><w:br w:type='page'/></w:r></w:p>"+paragraph("关键事件时间线","Heading1");
        StringBuilder table=new StringBuilder("<w:tbl><w:tblPr><w:tblW w:w='9700' w:type='dxa'/><w:tblBorders>");
        for(String edge:List.of("top","left","bottom","right","insideH","insideV"))table.append("<w:").append(edge).append(" w:val='single' w:sz='4' w:color='D9D9D9'/>");
        table.append("</w:tblBorders><w:tblCellMar><w:top w:w='80' w:type='dxa'/><w:bottom w:w='80' w:type='dxa'/><w:left w:w='90' w:type='dxa'/><w:right w:w='90' w:type='dxa'/></w:tblCellMar></w:tblPr><w:tblGrid><w:gridCol w:w='900'/><w:gridCol w:w='900'/><w:gridCol w:w='1500'/><w:gridCol w:w='6400'/></w:tblGrid>");
        row(table,List.of("时间 秒","阵营","类型","详情"),true);
        for(var e:r.analysis().events())row(table,List.of(String.format(Locale.ROOT,"%.2f",e.time()),e.actor()==1?"蓝方":e.actor()==2?"橙方":"对局",e.type(),e.detail()),false);
        table.append("</w:tbl>");body+=table;
        String document="<?xml version='1.0' encoding='UTF-8'?><w:document xmlns:w='"+W+"' xmlns:r='http://schemas.openxmlformats.org/officeDocument/2006/relationships' xmlns:wp='http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing' xmlns:a='http://schemas.openxmlformats.org/drawingml/2006/main' xmlns:pic='http://schemas.openxmlformats.org/drawingml/2006/picture'><w:body>"+body+"<w:sectPr><w:pgSz w:w='11906' w:h='16838'/><w:pgMar w:top='900' w:right='1080' w:bottom='900' w:left='1080'/></w:sectPr></w:body></w:document>";
        try(ZipOutputStream zip=new ZipOutputStream(Files.newOutputStream(file))){
            entry(zip,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Default Extension='png' ContentType='image/png'/><Override PartName='/word/document.xml' ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml'/><Override PartName='/word/styles.xml' ContentType='application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml'/></Types>");
            entry(zip,"_rels/.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Id='doc' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument' Target='word/document.xml'/></Relationships>");
            entry(zip,"word/document.xml",document);
            entry(zip,"word/styles.xml","<w:styles xmlns:w='"+W+"'><w:docDefaults><w:rPrDefault><w:rPr><w:rFonts w:ascii='Calibri' w:eastAsia='宋体'/><w:sz w:val='22'/></w:rPr></w:rPrDefault><w:pPrDefault><w:pPr><w:spacing w:after='100' w:line='280' w:lineRule='auto'/></w:pPr></w:pPrDefault></w:docDefaults><w:style w:type='paragraph' w:default='1' w:styleId='Normal'><w:name w:val='Normal'/></w:style><w:style w:type='paragraph' w:styleId='Title'><w:name w:val='Title'/><w:basedOn w:val='Normal'/><w:rPr><w:b/><w:sz w:val='40'/></w:rPr></w:style><w:style w:type='paragraph' w:styleId='Heading1'><w:name w:val='heading 1'/><w:basedOn w:val='Normal'/><w:pPr><w:keepNext/></w:pPr><w:rPr><w:b/><w:sz w:val='30'/></w:rPr></w:style></w:styles>");
            entry(zip,"word/_rels/document.xml.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Id='styles' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles' Target='styles.xml'/><Relationship Id='rId1' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/image' Target='media/trend.png'/><Relationship Id='rId2' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/image' Target='media/heat.png'/></Relationships>");
            entry(zip,"word/media/trend.png",png(BattleCharts.trend(r,1000,360)));entry(zip,"word/media/heat.png",png(BattleCharts.heats(r,1000,360)));
        }
    }
    private static void row(StringBuilder out,List<String> cells,boolean header){
        int[] widths={900,900,1500,6400};out.append("<w:tr>");if(header)out.append("<w:trPr><w:tblHeader/></w:trPr>");
        for(int i=0;i<cells.size();i++)out.append("<w:tc><w:tcPr><w:tcW w:w='").append(widths[i]).append("' w:type='dxa'/>").append(header?"<w:shd w:fill='E6EEF8'/>":"").append("</w:tcPr>").append(paragraph(cells.get(i),"Normal")).append("</w:tc>");out.append("</w:tr>");
    }
    public static void pdf(Path file,MatchReport report)throws IOException{
        try(PDDocument document=new PDDocument()){
            Path font=Path.of(System.getProperty("territory.font",System.getenv().getOrDefault("WINDIR","C:/Windows")+"/Fonts/simhei.ttf"));
            if(!Files.isRegularFile(font))throw new IOException("PDF 导出需要中文 TrueType 字体，请用 -Dterritory.font=字体.ttf 配置");
            PDFont typeface=PDType0Font.load(document,font.toFile());
            try(PdfPageWriter writer=new PdfPageWriter(document,typeface)){
                writer.text("领地争夺战 对局战报",22);writer.text("对局 "+report.id(),10);writer.text(report.endedAt()+" · "+report.mode(),11);
                writer.text(report.reason(),12);writer.text(stats(report),11);writer.image(BattleCharts.trend(report,1000,360));writer.image(BattleCharts.heats(report,1000,360));
                writer.text("热力图为实际到访次数，双方使用共同对数色阶。",10);
                writer.newPage();writer.text("关键事件时间线",20);
                for(var e:report.analysis().events())writer.text(String.format(Locale.ROOT,"%.2fs  %s  %s  %s",e.time(),e.actor()==1?"蓝方":e.actor()==2?"橙方":"对局",e.type(),e.detail()),11);
            }document.save(file.toFile());
        }
    }
    private static final class PdfPageWriter implements AutoCloseable{
        final PDDocument document;final PDFont font;PDPageContentStream stream;float y;
        PdfPageWriter(PDDocument document,PDFont font)throws IOException{this.document=document;this.font=font;newPage();}
        void newPage()throws IOException{if(stream!=null)stream.close();PDPage page=new PDPage(PDRectangle.A4);document.addPage(page);stream=new PDPageContentStream(document,page);y=790;}
        void text(String value,int size)throws IOException{
            StringBuilder line=new StringBuilder();
            for(char ch:value.toCharArray()){
                if(ch=='\n'||font.getStringWidth(line.toString()+ch)*size/1000>490){line(line.toString(),size);line.setLength(0);if(ch=='\n')continue;}
                line.append(ch);
            }if(!line.isEmpty())line(line.toString(),size);y-=5;
        }
        void line(String value,int size)throws IOException{if(y<55+size)newPage();stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(50,y);stream.showText(value);stream.endText();y-=size*1.45f;}
        void image(BufferedImage image)throws IOException{float height=490f*image.getHeight()/image.getWidth();if(y-height<55)newPage();stream.drawImage(LosslessFactory.createFromImage(document,image),50,y-height,490,height);y-=height+10;}
        @Override public void close()throws IOException{if(stream!=null)stream.close();}
    }
    private static String cell(String ref,Object value,int style){
        if(value instanceof Number)return "<c r='"+ref+"' s='"+style+"'><v>"+value+"</v></c>";
        return "<c r='"+ref+"' s='"+style+"' t='inlineStr'><is><t xml:space='preserve'>"+xml(value.toString())+"</t></is></c>";
    }
    private static String formula(String ref,String expression,double cache,int style){return "<c r='"+ref+"' s='"+style+"'><f>"+xml(expression)+"</f><v>"+cache+"</v></c>";}
    public static void excel(Path file,Dashboard dashboard)throws IOException{
        List<History> rows=dashboard.history();int last=Math.max(9,8+rows.size());long wins=rows.stream().filter(h->h.result().equals("WIN")).count(),valid=rows.stream().filter(h->!h.result().equals("VOID")).count();
        StringBuilder data=new StringBuilder("<row r='1'>").append(cell("A1","领地争夺战 历史战绩",1)).append("</row><row r='2'>").append(cell("A2","账号 "+dashboard.profile().username()+"；范围：最近 "+rows.size()+" 场记录",0)).append("</row>");
        data.append("<row r='5'>").append(cell("A5","导出记录数",1)).append(formula("B5","COUNTA(A9:A"+last+")",rows.size(),0)).append(cell("D5","所列有效胜率",1)).append(formula("E5","IFERROR(COUNTIF(D9:D"+last+",\"WIN\")/(COUNTA(D9:D"+last+")-COUNTIF(D9:D"+last+",\"VOID\")),0)",valid==0?0:(double)wins/valid,2)).append("</row>");
        data.append("<row r='6'>").append(cell("A6","积分净变化",1)).append(formula("B6","SUM(J9:J"+last+")",rows.stream().mapToInt(History::ratingDelta).sum(),0)).append(cell("D6","累计击杀",1)).append(formula("E6","SUM(G9:G"+last+")",rows.stream().mapToInt(History::kills).sum(),0)).append("</row><row r='8'>");
        String[] headers={"结束时间 UTC","对手","模式","结果码","己方格数","敌方格数","击杀","死亡","施法","积分变化","结束原因"};
        for(int i=0;i<headers.length;i++)data.append(cell(""+(char)('A'+i)+8,headers[i],1));data.append("</row>");int row=9;
        for(History h:rows){String ended=h.endedAt();try{ended=java.time.Instant.parse(ended).truncatedTo(java.time.temporal.ChronoUnit.SECONDS).toString();}catch(java.time.format.DateTimeParseException ignored){}
            Object[] values={ended,h.opponent(),h.mode(),h.result(),h.area(),h.enemyArea(),h.kills(),h.deaths(),h.casts(),h.ratingDelta(),h.reason()};data.append("<row r='").append(row).append("'>");for(int i=0;i<values.length;i++)data.append(cell(""+(char)('A'+i)+row,values[i],0));data.append("</row>");row++;}
        data.append("<row r='").append(last+2).append("'>").append(cell("A"+(last+2),"WIN 胜利；LOSS 失败；DRAW 平局；VOID 作废。统计仅覆盖本次导出记录。",0)).append("</row>");
        try(ZipOutputStream zip=new ZipOutputStream(Files.newOutputStream(file))){
            entry(zip,"[Content_Types].xml","<Types xmlns='http://schemas.openxmlformats.org/package/2006/content-types'><Default Extension='rels' ContentType='application/vnd.openxmlformats-package.relationships+xml'/><Default Extension='xml' ContentType='application/xml'/><Override PartName='/xl/workbook.xml' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml'/><Override PartName='/xl/worksheets/sheet1.xml' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml'/><Override PartName='/xl/styles.xml' ContentType='application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml'/></Types>");
            entry(zip,"_rels/.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Id='book' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument' Target='xl/workbook.xml'/></Relationships>");
            entry(zip,"xl/workbook.xml","<workbook xmlns='"+S+"' xmlns:r='http://schemas.openxmlformats.org/officeDocument/2006/relationships'><sheets><sheet name='历史战绩' sheetId='1' r:id='sheet'/></sheets><calcPr fullCalcOnLoad='1'/></workbook>");
            entry(zip,"xl/_rels/workbook.xml.rels","<Relationships xmlns='http://schemas.openxmlformats.org/package/2006/relationships'><Relationship Id='sheet' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet' Target='worksheets/sheet1.xml'/><Relationship Id='styles' Type='http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles' Target='styles.xml'/></Relationships>");
            entry(zip,"xl/styles.xml","<styleSheet xmlns='"+S+"'><fonts count='2'><font><sz val='11'/><name val='Microsoft YaHei'/></font><font><b/><sz val='11'/><color rgb='FFFFFFFF'/><name val='Microsoft YaHei'/></font></fonts><fills count='3'><fill><patternFill patternType='none'/></fill><fill><patternFill patternType='gray125'/></fill><fill><patternFill patternType='solid'><fgColor rgb='FF245A8D'/><bgColor indexed='64'/></patternFill></fill></fills><borders count='1'><border><left/><right/><top/><bottom/><diagonal/></border></borders><cellStyleXfs count='1'><xf numFmtId='0' fontId='0' fillId='0' borderId='0'/></cellStyleXfs><cellXfs count='3'><xf numFmtId='0' fontId='0' fillId='0' borderId='0' xfId='0'/><xf numFmtId='0' fontId='1' fillId='2' borderId='0' xfId='0' applyFill='1' applyFont='1'><alignment vertical='center' wrapText='1'/></xf><xf numFmtId='10' fontId='0' fillId='0' borderId='0' xfId='0' applyNumberFormat='1'/></cellXfs><cellStyles count='1'><cellStyle name='Normal' xfId='0' builtinId='0'/></cellStyles></styleSheet>");
            entry(zip,"xl/worksheets/sheet1.xml","<worksheet xmlns='"+S+"'><sheetViews><sheetView workbookViewId='0'><pane ySplit='8' topLeftCell='A9' activePane='bottomLeft' state='frozen'/></sheetView></sheetViews><sheetFormatPr defaultRowHeight='23'/><cols><col min='1' max='1' width='28' customWidth='1'/><col min='2' max='3' width='19' customWidth='1'/><col min='4' max='10' width='14' customWidth='1'/><col min='11' max='11' width='45' customWidth='1'/></cols><sheetData>"+data+"</sheetData><autoFilter ref='A8:K"+last+"'/><pageMargins left='0.3' right='0.3' top='0.5' bottom='0.5' header='0.2' footer='0.2'/></worksheet>");
        }
    }
    public static String read(Path file)throws Exception{
        if(Files.size(file)>25_000_000)throw new IOException("文件超过 25MB 预览上限");String name=file.getFileName().toString().toLowerCase(Locale.ROOT);
        if(name.endsWith(".pdf"))try(PDDocument document=Loader.loadPDF(file.toFile())){if(document.getNumberOfPages()>100)throw new IOException("预览上限为 100 页");return limit(new PDFTextStripper().getText(document));}
        if(!name.endsWith(".docx")&&!name.endsWith(".xlsx"))throw new IOException("支持 DOCX、PDF、XLSX");
        try(ZipFile zip=new ZipFile(file.toFile())){
            if(zip.size()>1000)throw new IOException("文件包含过多包项");
            if(name.endsWith(".docx"))return limit(paragraphs(document(zip,"word/document.xml"),W,"p"));
            List<String> shared=new ArrayList<>();if(zip.getEntry("xl/sharedStrings.xml")!=null){NodeList strings=document(zip,"xl/sharedStrings.xml").getElementsByTagNameNS(S,"si");for(int i=0;i<strings.getLength();i++)shared.add(strings.item(i).getTextContent());}
            StringBuilder text=new StringBuilder();
            for(ZipEntry e:Collections.list(zip.entries()))if(e.getName().matches("xl/worksheets/sheet[0-9]+\\.xml")){
                text.append(e.getName()).append('\n');NodeList rows=document(zip,e.getName()).getElementsByTagNameNS(S,"row");
                for(int i=0;i<rows.getLength();i++){
                    NodeList cells=((Element)rows.item(i)).getElementsByTagNameNS(S,"c");
                    for(int j=0;j<cells.getLength();j++){
                        Element c=(Element)cells.item(j);String type=c.getAttribute("t"),value;
                        if(type.equals("inlineStr"))value=c.getTextContent();else{NodeList values=c.getElementsByTagNameNS(S,"v");value=values.getLength()==0?"":values.item(0).getTextContent();if(type.equals("s")){int index=Integer.parseInt(value);if(index<0||index>=shared.size())throw new IOException("Invalid shared string");value=shared.get(index);}}
                        text.append(c.getAttribute("r")).append(": ").append(value).append("   ");
                    }text.append('\n');if(text.length()>100000)return limit(text.toString());
                }
            }return limit(text.toString());
        }
    }
    private static Document document(ZipFile zip,String path)throws Exception{
        ZipEntry e=zip.getEntry(path);if(e==null)throw new IOException("缺少文档部件："+path);byte[] bytes;
        try(InputStream in=zip.getInputStream(e)){bytes=in.readNBytes(8_000_001);}if(bytes.length>8_000_000)throw new IOException("XML 部件超过读取上限");
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();factory.setNamespaceAware(true);factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);factory.setFeature("http://xml.org/sax/features/external-general-entities",false);factory.setFeature("http://xml.org/sax/features/external-parameter-entities",false);factory.setXIncludeAware(false);factory.setExpandEntityReferences(false);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
    }
    private static String paragraphs(Document document,String namespace,String tag){StringBuilder text=new StringBuilder();NodeList nodes=document.getElementsByTagNameNS(namespace,tag);for(int i=0;i<nodes.getLength();i++)text.append(nodes.item(i).getTextContent()).append('\n');return text.toString();}
    private static String limit(String value){return value.length()>100000?value.substring(0,100000)+"\n（预览截断）":value;}
}
