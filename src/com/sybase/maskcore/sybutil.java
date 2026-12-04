package com.sybase.maskcore;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.apache.commons.io.IOUtils;

import com.sybase.jdbc4.jdbc.SybBCP;
import com.sybase.jdbc4.jdbc.SybDriver;


/**
 * Created by zeliang.zhang on 2017/2/10.
 */
public class sybutil {
    public void execsql()
    {
        String s="",sql="select top 200 * from wdi_data";
        long beginTime = System.currentTimeMillis();
        SybBCP bcp =null;
        try {
            //Class.forName("net.sourceforge.jtds.jdbc.Driver");
            SybDriver sybDriver = (SybDriver) Class.forName("com.sybase.jdbc4.jdbc.SybDriver").newInstance();
            DriverManager.registerDriver(sybDriver);

            bcp = (SybBCP) DriverManager.getConnection("jdbc:jbcp:sybase://frank:5000/ods_wdi", "sa", "etms2000");
            String[] columnsArray={"888888888888888888","DOM","IBRD loans and IDA credits (DOD, current US$)ttt","DT.DOD.MWBG.CD","0.0000","0.0000","0.0000","0.0000","0.0000","0.0000","0.0000","0.0000","0.0000","0.0000","10549000.0000","25000000.0000","25285000.0000","26100000.0000","26825000.0000","27223000.0000","31053000.0000","34516000.0000","42429000.0000","46489000.0000","83435000.0000","114934000.0000","137598000.0000","160748000.0000","140943000.0000","173585000.0000","201233000.0000","240047000.0000","214139000.0000","221776000.0000","258414000.0000","273435000.0000","274555000.0000","279720000.0000","294151000.0000","299824000.0000","260577000.0000","224809000.0000","219375000.0000","289844000.0000","305820000.0000","329952000.0000","362827000.0000","361590000.0000","390241000.0000","415993000.0000","448069000.0000","481767000.0000","458198000.0000","756170000.0000","871677000.0000","858097000.0000","915774000.0000","901134000.0000","887921000.0000","931924000.0000","0.0000"};

            //bcp.sybbcpSendRow(columnsArray); // columnsArray是一个字符串数组

            bcp.bcpDone();

        } catch (SQLException e2) {
            System.out.println("数据库出错"+e2.toString());
        } catch (Exception e3) {
            System.out.println("异常出错"+e3.toString());
        }
        long endTime = System.currentTimeMillis();
        System.out.println("用时:"+(endTime-beginTime)+"毫秒");
    }
    public void commandStr(String cmdStr)  throws Exception{
    		String[] ncmdStr={"sh","-c",cmdStr};

            String os = System.getProperty("os.name");

            System.out.println("OS:"+os);

            final Process p;
            if(os.toLowerCase().startsWith("win")){
                 p =Runtime.getRuntime().exec(cmdStr);
            } else
                p =Runtime.getRuntime().exec(ncmdStr);

            new Thread(new Runnable() {

                @Override
                public void run() {
                    try {
                        String line = IOUtils.toString(p.getInputStream());
                        System.out.println("1:"+line);

                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }).start();

            String line = IOUtils.toString(p.getErrorStream());
            System.out.println("2:"+line);

            p.waitFor();
            p.destroy();
    }

    public String commandStr1(String cmdStr) throws IOException, SQLException
    {
        BufferedReader br = null;
        Process proc =null;

        String[] ncmdStr={"sh","-c",cmdStr};
        try {
            Runtime rt = Runtime.getRuntime();
            String os = System.getProperty("os.name");

            System.out.println("OS:"+os);
            if(os.toLowerCase().startsWith("win")){
                proc = rt.exec(cmdStr);
            } else
                proc = rt.exec(ncmdStr);
            System.out.println("exec process");

            br = new BufferedReader(new InputStreamReader(proc.getErrorStream()));
            String line1 = null;
            StringBuilder sb1 = new StringBuilder();
            while ((line1 = br.readLine()) != null) {
                sb1.append(line1 + "\n");
            }
            System.out.println("Error: "+sb1.toString());

            br = new BufferedReader(new InputStreamReader(proc.getInputStream()));
            String line2 = null;
            StringBuilder sb2 = new StringBuilder();
            while ((line2 = br.readLine()) != null) {
                sb2.append(line2 + "\n");
            }
            System.out.println("Message:"+sb2.toString());

            int exitCode = proc.waitFor();
            if (exitCode == 0) {
                System.out.println("true");
            }else
                System.out.println("false");

            return sb1.toString()+sb2.toString();
        } catch (Exception e) {
            return e.toString();
        }
        finally
        {
            if (br != null)
            {
                try {
                    br.close();
                } catch (Exception e) {
                    return e.toString();
                }
            }
            return "OK";
        }
    }
}
