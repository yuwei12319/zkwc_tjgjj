package com.zhhr.util;

import java.util.UUID;  

/** 
 * 生成UUID随机字符串的工具类 
 *  
 * @author lz 
 *  
 */  
public class UUIDUtil  
{  
  
    /** 
     * 获得一个UUID 
     *  
     * @return String UUID 
     */  
    public synchronized static String getUUID()  
    {  
        return UUID.randomUUID().toString().replaceAll("-", "");
    }  
   
 
    
}
