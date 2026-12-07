import com.ibm.broker.javacompute.MbJavaComputeNode;
import com.ibm.broker.plugin.MbElement;
import com.ibm.broker.plugin.MbException;
import com.ibm.broker.plugin.MbMessage;
import com.ibm.broker.plugin.MbMessageAssembly;
import com.ibm.broker.plugin.MbOutputTerminal;
import com.ibm.broker.plugin.MbUserException;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * JavaCompute node que recibe un mensaje XML con nombre y fecha de cumpleaños,
 * calcula el día de la semana correspondiente a esa fecha y responde con un
 * mensaje XML que contiene el nombre y el día calculado.
 *
 * Entrada esperada:
 *   <Message>
 *     <Name>Juan</Name>
 *     <Birthday>31/12/1985</Birthday>
 *   </Message>
 *
 * Respuesta generada:
 *   <Message>
 *     <Name>Juan</Name>
 *     <DiaSemana>Tu dia de nacimiento fue un MARTES</DiaSemana>
 *   </Message>
 */
public class DiaSemanaJavaCompute extends MbJavaComputeNode {

    private static final String[] DIAS_SEMANA = {
        "DOMINGO", "LUNES", "MARTES", "MIERCOLES", "JUEVES", "VIERNES", "SABADO"
    };

    private static final String DATE_FORMAT = "dd/MM/yyyy";

    @Override
    public void evaluate(MbMessageAssembly inAssembly) throws MbException {

        MbOutputTerminal outTerminal = getOutputTerminal("out");

        MbMessage inMessage = inAssembly.getMessage();
        MbMessage outMessage = new MbMessage(inMessage);
        MbMessageAssembly outAssembly = new MbMessageAssembly(inAssembly, outMessage);

        try {
            // Leer los valores de entrada desde el árbol XMLNSC
            MbElement xmlnsRoot = inMessage.getRootElement()
                    .getFirstElementByPath("XMLNSC/Message");

            if (xmlnsRoot == null) {
                throw new MbUserException(this, "evaluate()", "", "",
                        "El elemento raiz <Message> no fue encontrado en el mensaje de entrada.", null);
            }

            MbElement nameElement     = xmlnsRoot.getFirstElementByPath("Name");
            MbElement birthdayElement = xmlnsRoot.getFirstElementByPath("Birthday");

            if (nameElement == null || birthdayElement == null) {
                throw new MbUserException(this, "evaluate()", "", "",
                        "Los elementos <Name> y <Birthday> son obligatorios.", null);
            }

            String name     = (String) nameElement.getValue();
            String birthday = (String) birthdayElement.getValue();

            // Calcular el día de la semana
            String diaSemana = calcularDiaSemana(birthday);

            // Construir el mensaje de salida en el árbol XMLNSC
            MbElement outRoot = outMessage.getRootElement();

            // Eliminar cualquier contenido previo del árbol XMLNSC de salida
            MbElement outXmlns = outRoot.getFirstElementByPath("XMLNSC");
            if (outXmlns != null) {
                outXmlns.delete();
            }

            MbElement outXmlnsNew = outRoot.createElementAsLastChild("XMLNSC");
            MbElement outMsg      = outXmlnsNew.createElementAsLastChild(MbElement.TYPE_NAME, "Message", null);

            outMsg.createElementAsLastChild(MbElement.TYPE_NAME_VALUE, "Name",     name);
            outMsg.createElementAsLastChild(MbElement.TYPE_NAME_VALUE, "DiaSemana",
                    "Tu dia de nacimiento fue un " + diaSemana);

        } catch (MbUserException e) {
            throw e;
        } catch (Exception e) {
            throw new MbUserException(this, "evaluate()", "", "",
                    "Error al procesar el mensaje: " + e.getMessage(), null);
        } finally {
            outTerminal.propagate(outAssembly);
        }
    }

    /**
     * Convierte una cadena con formato "dd/MM/yyyy" al nombre del día de la semana
     * en español y en mayúsculas.
     *
     * @param fechaStr fecha en formato "dd/MM/yyyy"
     * @return nombre del día de la semana en español (ej. "MARTES")
     * @throws MbUserException si el formato de la fecha es inválido
     */
    private String calcularDiaSemana(String fechaStr) throws MbUserException {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat(DATE_FORMAT, Locale.ENGLISH);
            sdf.setLenient(false);
            Date fecha = sdf.parse(fechaStr);

            Calendar cal = Calendar.getInstance();
            cal.setTime(fecha);

            int diaSemanaIndex = cal.get(Calendar.DAY_OF_WEEK); // 1=SUNDAY ... 7=SATURDAY
            return DIAS_SEMANA[diaSemanaIndex - 1];

        } catch (ParseException e) {
            throw new MbUserException(this, "calcularDiaSemana()", "", "",
                    "Formato de fecha invalido: '" + fechaStr + "'. Se esperaba dd/MM/yyyy.", null);
        }
    }
}
