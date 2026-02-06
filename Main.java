package uni.stbd;

import org.xml.sax.InputSource;

import javax.xml.xpath.*;
import java.io.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Main {
    public static void main(String[] args) {

        try (Connection connection = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/hr",
                "postgres",
                "postgres"
        )) {
            PreparedStatement preparedStatement = connection.prepareStatement(
                    "select query_to_xml('select * from public.employees order by employee_id asc limit 10', true, false, '')"
            );
            ResultSet resultSet = preparedStatement.executeQuery();
            try (PrintWriter printWriter = new PrintWriter("C:/Projects/bazi_danni/hr_export.xml")){
                if (resultSet.next()) {
                    SQLXML xmlData = resultSet.getSQLXML(1);
                    String xml = xmlData.getString();
                    XPath xPath = XPathFactory.newInstance().newXPath();

                    //checksum e сумата от всички идентификатори и заплати от експорта
                    double checksum = 0;
                    int counter = 1;
                    while (counter <= (Double) xPath.evaluate("count(/table/row)",
                            new InputSource(new StringReader(xml)), XPathConstants.NUMBER)) {
                        checksum = checksum + (Double) xPath.evaluate("/table/row[" + counter + "]/employee_id",
                                new InputSource(new StringReader(xml)), XPathConstants.NUMBER);
                        checksum = checksum + (Double) xPath.evaluate("/table/row[" + counter + "]/salary",
                                new InputSource(new StringReader(xml)), XPathConstants.NUMBER);
                        counter++;
                    }
                    int finalChecksum = (int) checksum;

                    String timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                    printWriter.printf("<hrExport table=\"employees\" exportedAt=\"%s\" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">%n", timestamp);
                    printWriter.println("<root xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\">");
                    printWriter.println(xmlData.getString());
                    printWriter.println("<control>");
                    printWriter.println("  <rowCount>" +
                            xPath.evaluate("count(/table/row)", new InputSource(new StringReader(xml)))
                            + "</rowCount>");
                    printWriter.println("  <columnCount>" +
                            xPath.evaluate("count(/table/row[1]/*)", new InputSource(new StringReader(xml)))
                            + "</columnCount>");
                    printWriter.println("  <minId>" +
                            xPath.evaluate("/table/row[1]/employee_id", new InputSource(new StringReader(xml)))
                            + "</minId>");
                    printWriter.println("  <maxId>" +
                            xPath.evaluate("/table/row[last()]/employee_id", new InputSource(new StringReader(xml)))
                            + "</maxId>");
                    printWriter.println("  <checksum>" + finalChecksum + "</checksum>");
                    printWriter.println("</control>");
                    printWriter.println("</hrExport>");
                }
            } catch (FileNotFoundException e) {
                e.printStackTrace();
            } catch (XPathExpressionException e) {
                throw new RuntimeException(e);
            }
        }
        catch (SQLException e) {
            e.printStackTrace();
        }
    }
}