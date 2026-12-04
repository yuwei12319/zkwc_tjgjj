package com.zhhr.dla.excel;


import java.io.*;

public class TongJi2023 {


    public static void main(String str) throws IOException {
        String fileName ="F:\\DSDcompare\\2024tongji\\2023生产数据申请审批记录.csv";

        BufferedInputStream bis = null;
        BufferedReader reader   = null;
        InputStreamReader inputStreamReader = null;
        bis = new BufferedInputStream(new FileInputStream(new File(fileName)));
        try {
            inputStreamReader =  new InputStreamReader(bis, "GBK");
            reader  = new BufferedReader(inputStreamReader, 10 * 1024 * 1024);//200M缓存
        }catch (Exception e) {
            e.printStackTrace();
        }
        String line = "";
        StringBuffer StrBufer = new StringBuffer();

        while((line = reader.readLine()) != null){
        System.out.println(line);
        }
    }

}
