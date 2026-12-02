package territory.core;

import java.io.*;
import java.util.Properties;

/** Values are loaded once from the bundled, reviewable properties file. */
final class SkillConfig {
    private static final Properties VALUES=new Properties();
    static {
        try(InputStream input=SkillConfig.class.getResourceAsStream("/tactics.properties")) {
            if(input!=null)VALUES.load(input);
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    static double value(String name,double fallback) {
        double result=Double.parseDouble(VALUES.getProperty(name,Double.toString(fallback)));
        if(!Double.isFinite(result)||result<0)throw new IllegalArgumentException("Invalid configuration: "+name);
        return result;
    }
}
