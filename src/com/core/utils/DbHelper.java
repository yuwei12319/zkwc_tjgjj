package com.core.utils;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import com.zhhr.entity.Dictionary;
import com.zhhr.util.DictUtil;
import org.apache.log4j.Logger;

import com.zhhr.util.ParamUtil;

/**
 * @author Administrator
 *  
 */
@SuppressWarnings("unused")
public class DbHelper {
	
	public static Logger logger = Logger.getLogger(DbHelper.class);

	/** CIRRO数据库关键字KEY */
	public static final String DB_CIRRO_KEY_WORD = "CirroDataDBKeyWord";

	/**
	 * 得到类型数据库默认分页数配置(方法2)
	 * 直接到二元库中取得分页数
	 * @param dataBaseType
	 * @return
	 */
	public static Long getDefaultPagingNumRW(String dataBaseType){
		   
		   Long defaultPagingNum = null;
		   String defaultPagingNumCode = null;
		   if("ORACLE".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "ORACLE_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("DB2".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode = "DB2_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("DB2DPF".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode = "DB2DPF_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("AS400".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "AS400_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("BM".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "BM_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("MYSQL".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "MYSQL_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("TIDB".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "TIDB_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("UXDB".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "UXDB_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("POSTGRESQL".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "POSTGRESQL_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("INFORMIX".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "INFORMIX_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("SQLSERVER".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "SQLSERVER_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("HIVE".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "HIVE_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("HIVE_XH".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "HIVE_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("SYBASE".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "SYBASE_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("GBASE".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "GBASE_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("Teradata".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "TERADATA_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("DM".equalsIgnoreCase(dataBaseType)){
			   defaultPagingNumCode =  "DM_DEFAULT_PAGING_NUM";
			   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   
		   } else if ("MongoDB".equalsIgnoreCase(dataBaseType))
		    {
			      defaultPagingNumCode = "MONGODB_DEFAULT_PAGING_NUM";
			      if ((ParamUtil.getParamValue(defaultPagingNumCode) == null) || ("".equals(ParamUtil.getParamValue(defaultPagingNumCode))) || ("0".equals(ParamUtil.getParamValue(defaultPagingNumCode)))) {
			        logger.info("请在系统参数中添加“参数标识” 为" + defaultPagingNumCode + "的参数 并且 系统参数值输入大于0的数字");
			      } else {
			        try
			        {
			          defaultPagingNum = Long.valueOf(Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode)));
			        }
			        catch (NumberFormatException e)
			        {
			          logger.info("请在系统参数中“参数标识” 为" + defaultPagingNumCode + "的系统参数值输入大于0的数字");
			          e.printStackTrace();
			        }
			      }
			    } else if ("HBASE".equalsIgnoreCase(dataBaseType))
			    {
				      defaultPagingNumCode = "HBASE_DEFAULT_PAGING_NUM";
				      if ((ParamUtil.getParamValue(defaultPagingNumCode) == null) || ("".equals(ParamUtil.getParamValue(defaultPagingNumCode))) || ("0".equals(ParamUtil.getParamValue(defaultPagingNumCode)))) {
				        logger.info("请在系统参数中添加“参数标识” 为" + defaultPagingNumCode + "的参数 并且 系统参数值输入大于0的数字");
				      } else {
				        try
				        {
				          defaultPagingNum = Long.valueOf(Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode)));
				        }
				        catch (NumberFormatException e)
				        {
				          logger.info("请在系统参数中“参数标识” 为" + defaultPagingNumCode + "的系统参数值输入大于0的数字");
				          e.printStackTrace();
				        }
				      }
				    }
			    else if("KINGBASE".equalsIgnoreCase(dataBaseType)){
				   defaultPagingNumCode =  "KINGBASE_DEFAULT_PAGING_NUM";
				   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
					   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
				   }else{
					   try{
						   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
					   }catch(NumberFormatException e){
						   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
						   e.printStackTrace();
					   }
				   }
			   } else if("CIRRODATA".equalsIgnoreCase(dataBaseType)){
				   defaultPagingNumCode =  "CIRRODATA_DEFAULT_PAGING_NUM";
				   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
					   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
				   }else{
					   try{
						   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
					   }catch(NumberFormatException e){
						   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
						   e.printStackTrace();
					   }
				   }
			   }else if("OBMYSQL".equalsIgnoreCase(dataBaseType)){
				   defaultPagingNumCode =  "OBMYSQL_DEFAULT_PAGING_NUM";
				   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
					   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字");
				   }else{
					   try{
						   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
					   }catch(NumberFormatException e){
						   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
						   e.printStackTrace();
					   }
				   }
		   		}else if("OBORACLE".equalsIgnoreCase(dataBaseType)){
				   defaultPagingNumCode =  "OBORACLE_DEFAULT_PAGING_NUM";
				   if(null==ParamUtil.getParamValue(defaultPagingNumCode)||"".equals(ParamUtil.getParamValue(defaultPagingNumCode))||"0".equals(ParamUtil.getParamValue(defaultPagingNumCode))){
					   logger.info("请在系统参数中添加“参数标识” 为"+defaultPagingNumCode+"的参数 并且 系统参数值输入大于0的数字");
				   }else{
					   try{
						   defaultPagingNum =  Long.parseLong(ParamUtil.getParamValue(defaultPagingNumCode));
					   }catch(NumberFormatException e){
						   logger.info("请在系统参数中“参数标识” 为"+defaultPagingNumCode+"的系统参数值输入大于0的数字");
						   e.printStackTrace();
					   }
				   }
		  	 	}

		   else{
			   logger.error("不支持的数据库类型");
		   }
		   return defaultPagingNum;
		   
	   }
	 /**
	 * 得到类型数据库默认提交数配置
	 * @param dataBaseType
	 * @return
	 */
	public static Long getDefaultSubmitNumRW(String dataBaseType){
		   
		   Long defaultSubmitNum = null;
		   String defaultSubmitNumCode = null;
		   if("ORACLE".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "ORACLE_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
			   
			   
		   }
		   else if("DB2".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "DB2_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("DB2DPF".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "DB2DPF_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("AS400".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "AS400_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }
		   else if("BM".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "BM_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("MYSQL".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "MYSQL_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("TiDB".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "MYSQL_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("UXDB".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "UXDB_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("POSTGRESQL".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "POSTGRESQL_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("INFORMIX".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "INFORMIX_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("SQLSERVER".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "SQLSERVER_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   } else if("HIVE".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "HIVE_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("HIVE_XH".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "HIVE_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("GBASE".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "GBASE_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("Teradata".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "TERADATA_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   }else if("DM".equalsIgnoreCase(dataBaseType)){
			   defaultSubmitNumCode =  "DM_DEFAULT_SUBMIT_NUM";
			   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
				   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
			   }else{
				   try{
					   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
				   }catch(NumberFormatException e){
					   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
					   e.printStackTrace();
				   }
			   }
		   
		   }else if ("MongoDB".equalsIgnoreCase(dataBaseType))
		    {
			      defaultSubmitNumCode = "MONGODB_DEFAULT_SUBMIT_NUM";
			      if ((ParamUtil.getParamValue(defaultSubmitNumCode) == null) || ("".equals(ParamUtil.getParamValue(defaultSubmitNumCode))) || ("0".equals(ParamUtil.getParamValue(defaultSubmitNumCode)))) {
			        logger.info("请在系统参数中添加“参数标识” 为" + defaultSubmitNumCode + "的参数 并且 系统参数值输入大于0的数字");
			      } else {
			        try
			        {
			          defaultSubmitNum = Long.valueOf(Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode)));
			        }
			        catch (NumberFormatException e)
			        {
			          logger.info("请在系统参数中“参数标识” 为" + defaultSubmitNumCode + "的系统参数值输入大于0的数字");
			          e.printStackTrace();
			        }
			      }
			    }else if ("HBASE".equalsIgnoreCase(dataBaseType))
			    {
				      defaultSubmitNumCode = "HBASE_DEFAULT_SUBMIT_NUM";
				      if ((ParamUtil.getParamValue(defaultSubmitNumCode) == null) || ("".equals(ParamUtil.getParamValue(defaultSubmitNumCode))) || ("0".equals(ParamUtil.getParamValue(defaultSubmitNumCode)))) {
				        logger.info("请在系统参数中添加“参数标识” 为" + defaultSubmitNumCode + "的参数 并且 系统参数值输入大于0的数字");
				      } else {
				        try
				        {
				          defaultSubmitNum = Long.valueOf(Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode)));
				        }
				        catch (NumberFormatException e)
				        {
				          logger.info("请在系统参数中“参数标识” 为" + defaultSubmitNumCode + "的系统参数值输入大于0的数字");
				          e.printStackTrace();
				        }
				      }
				    }
			    
			    else if("KINGBASE".equalsIgnoreCase(dataBaseType)){
					   defaultSubmitNumCode =  "KINGBASE_DEFAULT_SUBMIT_NUM";
					   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
						   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
					   }else{
						   try{
							   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
						   }catch(NumberFormatException e){
							   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
							   e.printStackTrace();
						   }
					   }
					   
					   
				   }else if("CIRRODATA".equalsIgnoreCase(dataBaseType)){
					   defaultSubmitNumCode =  "CIRRODATA_DEFAULT_SUBMIT_NUM";
					   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
						   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字"); 
					   }else{
						   try{
							   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
						   }catch(NumberFormatException e){
							   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
							   e.printStackTrace();
						   }
					   }
					   
					   
				   }else if("OBORACLE".equalsIgnoreCase(dataBaseType)){
					   defaultSubmitNumCode =  "OBORACLE_DEFAULT_SUBMIT_NUM";
					   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
						   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字");
					   }else{
						   try{
							   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
						   }catch(NumberFormatException e){
							   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
							   e.printStackTrace();
						   }
					   }
					}else if("OBMYSQL".equalsIgnoreCase(dataBaseType)){
					   defaultSubmitNumCode =  "OBMYSQL_DEFAULT_SUBMIT_NUM";
					   if(null==ParamUtil.getParamValue(defaultSubmitNumCode)||"".equals(ParamUtil.getParamValue(defaultSubmitNumCode))||"0".equals(ParamUtil.getParamValue(defaultSubmitNumCode))){
						   logger.info("请在系统参数中添加“参数标识” 为"+defaultSubmitNumCode+"的参数 并且 系统参数值输入大于0的数字");
					   }else{
						   try{
							   defaultSubmitNum =  Long.parseLong(ParamUtil.getParamValue(defaultSubmitNumCode));
						   }catch(NumberFormatException e){
							   logger.info("请在系统参数中“参数标识” 为"+defaultSubmitNumCode+"的系统参数值输入大于0的数字");
							   e.printStackTrace();
						   }
					   }
		  		 	}else {
						logger.error("不支持的数据库类型");
			        }
		   
		   return defaultSubmitNum;
		   
	   }
	   
	   public static String getCreateTableSqlByDbType(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,
			   String tgtTableName,String sourceDataBaseType,String tgttablespace) throws Exception{
		   String createTableSql = null;
		   if("ORACLE".equalsIgnoreCase(sourceDataBaseType)){
			   
			   createTableSql = getOracleCreateTableSqlByDatebase(srcCon, srcTableOwner, srcTableName, targetOwner, tgtTableName,tgttablespace);
		   }
		   else if("DB2".equalsIgnoreCase(sourceDataBaseType)){
					//Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName,int dataLength){
	   
			  createTableSql = getDb2CreateTableSqlBySyscolumn(srcCon, srcTableOwner, srcTableName, targetOwner, tgtTableName);
		   }else if("OBORACLE".equalsIgnoreCase(sourceDataBaseType)){

			   createTableSql = getOBOracleCreateTableSqlByDatebase(srcCon, srcTableOwner, srcTableName, targetOwner, tgtTableName,tgttablespace);
		   }
		   else{
			   logger.error("不支持的数据库类型");
		   }
		   
		   return createTableSql;
	   }
	
	  /**
	   * Oracle 方式一
	   * 获取目标库创建表SQL语句
	   */
	    public static String getCreateTableSqlByColumnName(Connection srcCon,String srcTableName, String tgtTableName, String tableOwner, String targetOwner,int dataLength)
	      throws Exception
	    {

	      StringBuilder strBuf = new StringBuilder();
	      Statement st = null;
	      ResultSet rst = null;
	      ResultSetMetaData metaData = null;

	    try {
	    	strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
	    	String sql = "select * from \""+tableOwner+"\".\""+srcTableName+"\"  where 1=2";
			st = srcCon.createStatement();
			rst = st.executeQuery(sql);
			metaData = rst.getMetaData();
			int count = metaData.getColumnCount();
			for(int i=1;i<=metaData.getColumnCount();i++){
				String columnName = metaData.getColumnName(i); //获取指定列的列名称
				String srcColDataType = metaData.getColumnTypeName(i);//返回指定列的数据类型在数据源中的名称。它的返回值是一个String对象；
				strBuf.append(columnName + " " + srcColDataType + "("
						+ dataLength + "),");
			}
			strBuf.append(")");
			String createTableSql = strBuf.toString().replace(",)", ")");
			return createTableSql;
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}finally{
			if(st != null)
			   st.close();
			if(rst != null)
			   rst.close();
		}
	}
	/**
	 * 获取创建表SQL语句 方式二
	 * *****SELECT DBMS_METADATA.GET_DDL('TABLE','DEPT','SCOTT') FROM DUAL;
	 * @throws Exception *****
	 */
	public static String getOracleCreateTableSqlByDatebaseBak250329(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,String tgtTableName,String tgttablespace) throws Exception{
		Helper helper = new Helper();
		//获取分析表SQL
		String createSql = helper.getSqlByActivityKey("ORACLE","GET_CREATESQL");


		createSql = createSql.replace("$owner",targetOwner).replace("$tableName",tgtTableName);
		String sql1 = "begin " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',FALSE ); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
				"end; ";
		Statement st = null;
		ResultSet rst = null;
		StringBuilder strBuf = new StringBuilder();
		try {
			st = srcCon.createStatement();
			st.execute(sql1);
			rst = st.executeQuery(createSql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str;
				s = str.replace(") USAGE QUEUE",") ");//去掉建表语句最后面的 USAGE QUEUE
			}
			//String createTableSql = strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"").append(s).toString();
			String createTableSql = s.replace(srcTableOwner+"."+srcTableName, targetOwner+"."+tgtTableName).replace("\""+srcTableOwner+"\".\""+srcTableName+"\"", "\""+targetOwner+"\".\""+tgtTableName+"\"");
			// zxs add 2017-03-10 暂时如此处理
			/*if(createTableSql.contains("ON COMMIT DELETE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT DELETE ROWS"));
			}
			if(createTableSql.contains("ON COMMIT PRESERVE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT PRESERVE ROWS"));
			}*/
			//使用特殊字符防止切割的错误
			if(tgttablespace != null && !"".equals(tgttablespace))
				//	createTableSql = createTableSql + " tablespace " + tgttablespace + ";";

				createTableSql = createTableSql.replaceFirst(";", " tablespace " + tgttablespace + ";");

			else{
				createTableSql = createTableSql + ";";
			}
			// zxs add end 2017-03-10
			//查询表注释
			String tableComments = "select comments from all_tab_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(tableComments);
			while(rst.next()){
				if(null!=rst.getString("comments")){
					createTableSql = createTableSql +"comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+rst.getString("comments").replace("'","''").replace(";", "；")+"';";
				}
			}
			//查询列注释
			String columnComments = "select COLUMN_NAME cols,COMMENTS from all_col_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(columnComments);
			while(rst.next()){
				if(null!=rst.getString("cols") && null!=rst.getString("COMMENTS"))
					createTableSql = createTableSql +"comment on column \""+targetOwner+"\".\""+tgtTableName+"\".\""+rst.getString("cols")+"\" is '"+rst.getString("COMMENTS").replace("'","''").replace(";", "；")+"';";
			}
			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
			//return null;
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception(e);
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}

	}
	/**
	 * 获取创建表SQL语句 方式二
	 * *****SELECT DBMS_METADATA.GET_DDL('TABLE','DEPT','SCOTT') FROM DUAL;
	 * @throws Exception *****
	 */
	public static String getOracleCreateTableSqlByDatebase(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,String tgtTableName,String tgttablespace) throws Exception{
		Helper helper = new Helper();
		//获取分析表SQL
		String createSql = helper.getSqlByActivityKey("ORACLE","GET_CREATESQL");
		createSql = createSql.replace("$owner",srcTableOwner).replace("$tableName",srcTableName);
		//控制是否格式化 DDL 语句（换行、缩进）。
		//DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', FALSE);
		String setSql = helper.getSqlByActivityKey("ORACLE","SETPARS");
		/*String setSql = "begin " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', TRUE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', TRUE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',FALSE ); " +
   	 		"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
   	 		"end; ";*/
		Statement st = null;
	    ResultSet rst = null;
	    StringBuilder strBuf = new StringBuilder();
	    try {
	    	st = srcCon.createStatement();
	    	logger.info("setSql:"+setSql);
	    	st.execute(setSql);
	    	logger.info("createSql:"+createSql);
			rst = st.executeQuery(createSql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str;
				//s = str.replace(") USAGE QUEUE",") ");//去掉建表语句最后面的 USAGE QUEUE
			}
			//String createTableSql = strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"").append(s).toString();
			String createTableSql = s.replace(srcTableOwner+"."+srcTableName, targetOwner+"."+tgtTableName).replace("\""+srcTableOwner+"\".\""+srcTableName+"\"", "\""+targetOwner+"\".\""+tgtTableName+"\"");
				createTableSql = createTableSql + ";";

			String getIndexSQL = helper.getSqlByActivityKey("ORACLE","GET_INDEXSQL");
			getIndexSQL = getIndexSQL.replace("$owner",srcTableOwner).replace("$tableName",srcTableName);
			logger.info("getIndexSQL:"+getIndexSQL);

			rst=st.executeQuery(getIndexSQL);
			String indexSql = "";
			while(rst.next()){
				Clob clob = rst.getClob(1);
				indexSql = indexSql+oracleClob2Str(clob)+";";
				logger.info("indexSql=:"+indexSql);
			}
			logger.info("createTableSql=:"+createTableSql);

			indexSql = indexSql.replace(srcTableOwner+"."+srcTableName, targetOwner+"."+tgtTableName).replace("\""+srcTableOwner+"\".\""+srcTableName+"\"", "\""+targetOwner+"\".\""+tgtTableName+"\"");

			indexSql = indexSql.replace("\""+srcTableOwner+"\"", "\""+targetOwner+"\"");

			createTableSql = createTableSql+indexSql+";";
			//查询表注释
			String tableComments = helper.getSqlByActivityKey("ORACLE","GET_COMMENTS");
			rst=st.executeQuery(tableComments);
			while(rst.next()){
				if(null!=rst.getString("comments")){
					createTableSql = createTableSql +"comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+rst.getString("comments").replace("'","''").replace(";", "；")+"';";
				}
			}
			//查询列注释
			String columnComments = "select COLUMN_NAME cols,COMMENTS from all_col_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(columnComments);
			while(rst.next()){
				if(null!=rst.getString("cols") && null!=rst.getString("COMMENTS"))
				createTableSql = createTableSql +"comment on column \""+targetOwner+"\".\""+tgtTableName+"\".\""+rst.getString("cols")+"\" is '"+rst.getString("COMMENTS").replace("'","''").replace(";", "；")+"';";
			}

			String par = (null==ParamUtil.getParamValue("createSQL"))?"":ParamUtil.getParamValue("createSQL");
			if(null!=par && !"".equals(par)){
				String[] pars = par.split(";",-1);
				for(String pa:pars){
					createTableSql = createTableSql.replace(pa,";"+pa);
				}
			}


			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception(e);
		}finally{
			try {
				if(st != null)
				   st.close();
				if(rst != null)
				   rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}
	}

	/**
	 * 获取创建表SQL语句 方式二
	 * *****SELECT DBMS_METADATA.GET_DDL('TABLE','DEPT','SCOTT') FROM DUAL;
	 * @throws Exception *****
	 */
	public static String getOBOracleCreateTableSqlByDatebase(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,String tgtTableName,String tgttablespace) throws Exception{

		String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE','"+srcTableName+"','"+srcTableOwner+"') FROM DUAL";
		String sql1 = "begin " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', TRUE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',FALSE ); " +
				"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
				"end; ";
		Statement st = null;
		ResultSet rst = null;
		StringBuilder strBuf = new StringBuilder();
		try {
			st = srcCon.createStatement();
		//	st.execute(sql1);
			rst = st.executeQuery(sql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str;
				s = str.replace(") USAGE QUEUE",") ");//去掉建表语句最后面的 USAGE QUEUE

			}
			//String createTableSql = strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"").append(s).toString();
			String createTableSql = s.replace(srcTableOwner+"."+srcTableName, targetOwner+"."+tgtTableName).replace("\""+srcTableOwner+"\".\""+srcTableName+"\"", "\""+targetOwner+"\".\""+tgtTableName+"\"");
			// zxs add 2017-03-10 暂时如此处理
			/*if(createTableSql.contains("ON COMMIT DELETE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT DELETE ROWS"));
			}
			if(createTableSql.contains("ON COMMIT PRESERVE ROWS")){
				createTableSql= createTableSql.substring(0, createTableSql.lastIndexOf("ON COMMIT PRESERVE ROWS"));
			}*/
			//使用特殊字符防止切割的错误
			if(tgttablespace != null && !"".equals(tgttablespace))
				//	createTableSql = createTableSql + " tablespace " + tgttablespace + ";";

				createTableSql = createTableSql.replaceFirst(";", " tablespace " + tgttablespace + ";");

			else{
				createTableSql = createTableSql + ";";
			}
			// zxs add end 2017-03-10
			//查询表注释
			String tableComments = "select comments from all_tab_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(tableComments);
			while(rst.next()){
				if(null!=rst.getString("comments")){
					createTableSql = createTableSql +"comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+rst.getString("comments").replace("'","''").replace(";", "；")+"';";
				}
			}
			//查询列注释
			String columnComments = "select COLUMN_NAME cols,COMMENTS from all_col_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(columnComments);
			while(rst.next()){
				if(null!=rst.getString("cols") && null!=rst.getString("COMMENTS"))
					createTableSql = createTableSql +"comment on column \""+targetOwner+"\".\""+tgtTableName+"\".\""+rst.getString("cols")+"\" is '"+rst.getString("COMMENTS").replace("'","''").replace(";", "；")+"';";
			}
			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
			//return null;
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception(e);
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}

	}
	
	/**
	 *  获取创建表SQL语句 方式三
	 */
	
	public static String getCreateTableSqlByColumnType(){
		
		
		return null;
	}
	
	/**
	 *  oracleClob转换成String类型
	 */
	 public static String oracleClob2Str(Clob clob) throws Exception {
	       return (clob != null ? clob.getSubString(1, (int) clob.length()) : null);
	 }
	 

		/**
		 * 获取分页执行sql
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public static List<String> getPagingTableSQL(String tableOwner,String tableName,String columns,long splitNumber,Connection sourceConn) throws SQLException{
			
			String strQuery = "select NUM_ROWS from all_all_tables  where owner='"+tableOwner+"' and table_name='"+tableName+"'";
            long total = DBUtils.queryCount(strQuery, sourceConn);

			//表需线程数
			long tableThreadNum = (total / splitNumber) + 1;
			List<String> list = new  ArrayList<String>();
			for (int i = 1; i <= tableThreadNum; i++) {

				String thread_sql = "SELECT "+columns+" FROM (SELECT t.*, ROWNUM RN FROM (SELECT * FROM "
						+ tableName
						+ ") t WHERE ROWNUM <= "
						+ (i * splitNumber)
						+ ") WHERE RN > "
						+ ((i - 1) * splitNumber);
				list.add(thread_sql);
			}
			
			return list;
		}
		/**
		 *  方式二 获取DB2创建表SQL语句
		 *  源库和目标库都是DB2
		 */
		public static String getDb2CreateTableSqlBySyscolumn(Connection srcCon,String sourceOwner,String srcTableName, String targetOwner,String tgtTableName){

			StringBuilder strBuf = new StringBuilder();
		    Statement st = null;
		    ResultSet rst = null;
		    ResultSetMetaData metaData = null;
		    try {
		    	strBuf.append("CREATE TABLE  \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"(").toString();
		    	String sql = "select * from SYSIBM.SYSCOLUMNS where TBCREATOR = '"+sourceOwner+"' and TBNAME = '"+srcTableName+"' order by COLNO";
				st = srcCon.createStatement();
				rst = st.executeQuery(sql);
				while(rst.next()){
					String columnName = rst.getString("NAME"); //列名称
					String isNull = rst.getString("NULLS"); //是否为空
					String typeName = rst.getString("TYPENAME");//数据类型
					String longLength = rst.getString("LONGLENGTH"); //字段大小
					String scale = rst.getString("SCALE"); //小数位数
					/**
					 * BLOB,CLOB 控制是否产生事务日志
					 * NOT LOGGED COMPACT --不计入日志
					 * LOGGED --计入日志
					 */ 
					String logged = rst.getString("LOGGED");
					String compact = rst.getString("COMPACT");
					
					
					if("INTEGER".equalsIgnoreCase(typeName.trim()) || "SMALLINT".equalsIgnoreCase(typeName.trim()) ||
					   "BIGINT".equalsIgnoreCase(typeName.trim()) || "REAL".equalsIgnoreCase(typeName.trim()) ||
					   "DATE".equalsIgnoreCase(typeName.trim()) || "TIME".equalsIgnoreCase(typeName.trim()) ||
					   "TIMESTAMP".equalsIgnoreCase(typeName.trim()) ){
						strBuf.append(columnName + " " + typeName.trim() );
						
					}else if("DECIMAL".equalsIgnoreCase(typeName.trim())){
						strBuf.append(columnName + " " + typeName.trim() + "("
								+ longLength +","+scale+ ")");
					}else if(("BLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576) ||
						   ("CLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576) ||
						   ("DBCLOB".equalsIgnoreCase(typeName.trim()) && Integer.parseInt(longLength)==1048576)){
						    if("N".equalsIgnoreCase(logged.trim()) && "Y".equalsIgnoreCase(compact.trim())){
								strBuf.append(columnName + " " + typeName.trim() + "NOT LOGGED COMPACT");
							}else{
								strBuf.append(columnName + " " + typeName.trim() );
							}
					}else if("BLOB".equalsIgnoreCase(typeName.trim()) || "CLOB".equalsIgnoreCase(typeName.trim())
							|| "DBCLOB".equalsIgnoreCase(typeName.trim())){
						 long length = Long.parseLong(longLength);
						 long bytes = length / 1024 ;
						 String colLength = "";
						 if(bytes < 1024){
							 colLength = bytes+"K";
						 }else if(bytes> 1024 && bytes < 1048576){
							 bytes = length / 1024 / 1024;
							 colLength = bytes+"M";
						 }else{
							 bytes = length / 1024 / 1024 / 1024;
							 colLength = bytes+"G";
						 }
						 if("N".equalsIgnoreCase(logged.trim()) && "Y".equalsIgnoreCase(compact.trim())){
						     strBuf.append(columnName + " " + typeName.trim() + "("
										+ colLength + ")"+ " NOT LOGGED COMPACT");
						 }else{
							 strBuf.append(columnName + " " + typeName.trim() + "("
										+ colLength + ")");
						 }
					}else{
						strBuf.append(columnName + " " + typeName.trim() + "("
								+ longLength + ")");
					}
					if("N".equalsIgnoreCase(isNull)){
						strBuf.append(" NOT NULL ,");
					}else{
						strBuf.append(",");
					}
				} 
				strBuf.append(")");
				String createTableSql = strBuf.toString().replace(",)", ")");
				return createTableSql;
			} catch (Exception e) {
				e.printStackTrace();
				return null;
			}finally{
				try {
					if(st != null)
						st.close();
					if(rst != null)
						rst.close();
				} catch (Exception e2) {
					// TODO: handle exception
					e2.printStackTrace();
				}
			}
		}
		
		
		
		/**
		 * 获取分页执行sql
		 * @param tableOwner
		 * @param tableName
		 * @param columns
		 * @param splitNumber
		 * @param sourceConn
		 * @return
		 * @throws SQLException
		 */
		public static List<String> getPagingTableList(String tableOwner,String tableName,String columns,long startNumber,long endNumber,Connection sourceConn) throws SQLException{
			
			

				String thread_sql = "SELECT "+columns+" FROM (SELECT t.*, ROWNUM RN FROM (SELECT "+
				
				columns
				+" FROM "+tableOwner+"."
						+ tableName
						+ " where "+columns+" is not null ) t WHERE ROWNUM <= "
						+ startNumber
						+ ") WHERE RN > "
						+ endNumber;
			
			 return DBUtils.queryListString(thread_sql, sourceConn);
			
		}
		
		
		
		/**
		 * 添加主外键
		 * @param srcCon 源的链接
		 * @param tgtCon 目标的链接
		 * @param sourceDatabaseType 源库类型
		 * @param sourceTableOwner 源表用户
		 * @param sourceTableName 源表名
		 * @param targetTableOwner 目标表用户
		 * @param targetTableName 目标表名
		 * @throws SQLException
		 */
		public static void addConstraint(Connection srcCon, Connection tgtCon,String sourceDatabaseType,
				String sourceTableOwner,String sourceTableName,String targetTableOwner,String targetTableName) throws SQLException{
			//从源查出主键约束和此主键作为其他表的外键
			Helper helper = new Helper(); 
			String sql_constraint_info = helper.getSqlByActivityKey(sourceDatabaseType.toUpperCase(),"GET_CONSTRAINT_INFO");
			sql_constraint_info=sql_constraint_info.replace("$OWNER", sourceTableOwner);
			sql_constraint_info=sql_constraint_info.replace("$TABLENAME", sourceTableName);
			
			logger.info("查询主外键关系   GET_CONSTRAINT_INFO ="+sql_constraint_info);
			
			List<LinkedHashMap<String,String>> result = DBUtils.queryListMap(sql_constraint_info, srcCon);
			if(null == result){
				return;
			}
			
			//给目标添加约束
			Statement st = null;
			String pk = "";
			String sql = "";
			
			try {
				st = tgtCon.createStatement();
				for(int i = 0; i < result.size(); i++){
					LinkedHashMap<String, String> hm = (LinkedHashMap<String, String>) result.get(i);
					if(i==0){//添加主表的主键
						pk = hm.get("COLUMN_NAME");
						
						sql = "ALTER TABLE " + targetTableOwner + "."
						+ targetTableName + " ADD CONSTRAINT "
						+ hm.get("CONSNAME") + " PRIMARY KEY(" + pk
						+ ") ";
						logger.info("添加主键    add_pk_sql = "+sql);
						st.execute(sql);
					}else{//添加子表的外键
						sql = "ALTER TABLE " + targetTableOwner + "."
						+ hm.get("TBNAME") + " ADD CONSTRAINT "
						+ hm.get("CONSNAME") + " FOREIGN KEY("
						+ hm.get("COLUMN_NAME") + ") REFERENCES "
						+ targetTableOwner + "."
						+ targetTableName + "(" + pk + ") ";
						
						logger.info("添加子表外键  add_fk_sql = "+sql);
						st.addBatch(sql);
					}
				}
				st.executeBatch();
				//获取外键
				String sql_foreignKey = helper.getSqlByActivityKey(sourceDatabaseType.toUpperCase(),"GET_FOREIGNKEY_INFO");
				sql_foreignKey=sql_foreignKey.replace("$OWNER", sourceTableOwner);
				sql_foreignKey=sql_foreignKey.replace("$TABLENAME", sourceTableName);
				
				result = DBUtils.queryListMap(sql_constraint_info, srcCon);
				if (result == null) {
					return;
				}
				for (LinkedHashMap<String, String> hm : result) {
					sql = "ALTER TABLE " + targetTableOwner + "."
					+ targetTableName + " ADD CONSTRAINT "
					+ hm.get("CONSNAME") + " FOREIGN KEY("
					+ hm.get("CNAME") + ") REFERENCES "
					+ targetTableOwner + "." + hm.get("RTBNAME")
					+ "(" + hm.get("RNAME") + ") ";
					
					logger.info("添加主表外键  add_fk_sql = "+sql);
					
					st.addBatch(sql);
				}
				st.executeBatch();
			}catch(Exception e){
				logger.error(e.getMessage());
				e.printStackTrace();
			}finally{
				try {
					st.close();
				} catch (SQLException e) {
					logger.error(e.getMessage());
					e.printStackTrace();
				}
			}
		}
	
	
		/**
		 * 删除目标的主外键
		 * @param sourceDatabaseType 数据库类型
		 * @param conn 链接
		 * @param targetTableOwner 目标表用户
		 * @param targetTableName 目标表名
		 * @throws SQLException
		 */
		public static void delConstraint(String sourceDatabaseType,Connection conn,String targetTableOwner,
				String targetTableName) throws SQLException{
			//从源查出主键约束和此主键作为其他表的外键
			Helper helper = new Helper(); 
			String del_constraint_info = helper.getSqlByActivityKey(sourceDatabaseType.toUpperCase(),"GET_DEL_CONSTRAINT_INFO");
			
			del_constraint_info=del_constraint_info.replace("$OWNER", targetTableOwner);
			del_constraint_info=del_constraint_info.replace("$TABLENAME", targetTableName);
			
			logger.info("查询主键和此主键作为其他表的外键的sql = "+del_constraint_info);
			
			List<LinkedHashMap<String, String>> result = DBUtils.queryListMap(del_constraint_info, conn);
			if (result == null) {
				return;
			}

			// 目标删除约束
			Statement st = null;
			String pk = "";
			String sql = "";
			try {
				st = conn.createStatement();
				for (int i = 0; i < result.size(); i++) {
					LinkedHashMap<String, String> hm =  result.get(i);
					sql = "ALTER TABLE " + targetTableOwner + "."
							+ targetTableName + " drop CONSTRAINT "
							+ hm.get("CONSNAME") + " cascade drop index ";
					logger.info("删除主外键   del_pk_sql = "+sql);
					st.addBatch(sql);
				}
				st.executeBatch();
			} catch (SQLException e) {
				logger.error(e.getMessage());
				e.printStackTrace();
			}finally{
				try {
					st.close();
				} catch (SQLException e) {
					logger.error(e.getMessage());
					e.printStackTrace();
				}
			}
		}
		
		
		
		public static Map<String,String> getWhiteListMap(){
			
			Map<String,String> whiteListMap = new HashMap<String,String>();
			
			whiteListMap.put("白名单一","ATTRIBUTE1");
			whiteListMap.put("白名单二","ATTRIBUTE2");
			whiteListMap.put("白名单三","ATTRIBUTE3");
			whiteListMap.put("白名单四","ATTRIBUTE4");
			whiteListMap.put("白名单五","ATTRIBUTE5");
			whiteListMap.put("白名单六","ATTRIBUTE6");
			whiteListMap.put("白名单七","ATTRIBUTE7");
			whiteListMap.put("白名单八","ATTRIBUTE8");
			whiteListMap.put("白名单九","ATTRIBUTE9");
			whiteListMap.put("白名单十","ATTRIBUTE10");
			return whiteListMap;
			
		} 
		
	public static String getWhiteListName(String whiteName){
		Map<String,String> whiteListMap = getWhiteListMap();
		String whiteListName = whiteListMap.get(whiteName);
		if(null != whiteListName){
			return whiteListName;
		}else{
			logger.error("录入的白名单名称有误!["+whiteName+"]");
			return null;
		}
		
		
		//return whiteListMap.get(whiteName);
		
	} 
	/**
	 * 判断查询结果集中是否存在某列
	 * @param rs 查询结果集
	 * @param columnName 列名
	 * @return true 存在; false 不存咋
	 */
	public boolean isExistColumn(ResultSet rs, String columnName) {
		try {
			if (rs.findColumn(columnName) > 0 ) {
				return true;
			} 
		}
		catch (SQLException e) {
			return false;
		}
		
		return false;
	}
 	
	
	/*  DB                HIVE          大数据  
	  HDFS           null             大数据
	  DB                DB2            数据库
	  FILE             null             文件 
	  SFTP            null             文件
	  关系型数据库、数据仓库、大数据
	  */ 
	public static String getDataType(String mediaType,String dataBase){
		if(null == mediaType){
			return "其他";
		}
		if("DB".equals(mediaType)){
			if(null == dataBase){
				return "其他";
			}
			if("HIVE".equals(dataBase) || "HBASE".equals(dataBase)){
				return "大数据";
			}else{
				return "关系型数据库";
			}
		}
		
		if("FILE".equals(mediaType) || "SFTP".equals(mediaType)){
			return "文件";
		}
		
		if("HDFS".equals(mediaType)){
			return "大数据";
		}
		
		return "其他";	
	}

	/**
	 * sql中的关键字替换，关键字在‘系统字典’中进行定义
	 * @param dbKeyWord
	 * @param sql
	 * @return
	 */
	public static String sqlKeyWordsReplace(Map<String,String> dbKeyWordMap, String column) {
		try {
			//List<Dictionary> listDict = DictUtil.getdictDetailByParentCode(dbKeyWord);
			//Map<String, String> dbKeyWordMap = listDict.stream().collect(Collectors.toMap(k -> k.getCode().toUpperCase(), Dictionary::getValue));
			for (Map.Entry<String, String> entry : dbKeyWordMap.entrySet()) {
			//	logger.info("column.toUpperCase()=:"+column.toUpperCase()+"|entry.getKey()=:"+entry.getKey());
			//	logger.info("column.toUpperCase().equals(entry.getKey())=:"+column.toUpperCase().equals(entry.getKey()));
				if(column.toUpperCase().equals(entry.getKey())){
					String newField = entry.getValue();
					logger.info("Replace field " + column + " to " + newField);
					return newField;
				}
			}
		} catch (Exception e) {
			logger.error("Replace db key words error for column: " + column, e);
		}
		return column;
	}


	/* 测试方法 */
	public static void main(String[] args) {

		String sql ="ALTER TABLE;CREATE UNIUE";

			String[] pars = sql.split(";",-1);
			for(String pa:pars){
				System.out.println(pa);
			}

		try{
			System.out.println("正在连接数据库..........");
			Class.forName( "oracle.jdbc.driver.OracleDriver");//加载驱动程序类
			//String url = "jdbc:db2://192.168.1.131:50000/sample";//url为连接字符串

			//datablau_dam_uat/datablau@10.51.234.175:1521/oradb;
			//String url = "jdbc:oracle:thin:@//172.16.1.201:1521/orcl";//url为连接字符串
			String url = "jdbc:oracle:thin:@//172.16.1.120:1521/test";//url为连接字符串
			String user = "test";//数据库用户名
			//String pwd = "123456";//数据库密码
			String pwd = "test";//数据库密码
			Connection conn=(Connection) DriverManager.getConnection(url,user,pwd);
			System.out.println("数据库连接成功！！！");
			String sql1 = "begin " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'PRETTY', TRUE); " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SQLTERMINATOR', FALSE); " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS', TRUE); " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'REF_CONSTRAINTS', FALSE); " +
					//"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'CONSTRAINTS_AS_ALTER', TRUE); " +
					//"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'STORAGE', FALSE); " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'TABLESPACE',TRUE ); " +
					"DBMS_METADATA.set_transform_param(DBMS_METADATA.session_transform, 'SEGMENT_ATTRIBUTES', FALSE); " +
					"end; ";
			String s = getOracleCreatesql(conn,"TEST","TEST2","TEST1","AA",sql1);
			//String s = getLocalCreateTableSqlByDatebase(conn,"YUW_TEST32","ORDER_DETAIL","\"YUW_TEST32\""+"."+"\"MYTEST\"");

			sql1="SELECT DBMS_METADATA.GET_DDL('INDEX', INDEX_NAME, OWNER) FROM ALL_INDEXES WHERE TABLE_NAME = 'T_YWBL_TQ_TQSJB' AND OWNER = 'TEST'";
			Statement st = null;
			ResultSet rst = null;
			st = conn.createStatement();
			logger.info("setSql:"+sql1);
			st.execute(sql1);

			rst=st.executeQuery(sql1);
			String indexSql = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				indexSql = oracleClob2Str(clob);
				logger.info("indexSql=:"+indexSql);
			}
			//System.out.println(s);

		}catch(Exception e){
			System.out.println(e.getMessage());
			//e.printStackTrace();
			System.out.println("数据库连接失败! ! !");
		}
	}

	public static String getOracleCreatesql(Connection srcCon,String srcTableOwner,String srcTableName, String targetOwner,String tgtTableName,String sql1) throws Exception{

		String sql = "SELECT DBMS_METADATA.GET_DDL('TABLE','"+srcTableName+"','"+srcTableOwner+"') FROM DUAL";

		Statement st = null;
		ResultSet rst = null;
		StringBuilder strBuf = new StringBuilder();
		try {
			st = srcCon.createStatement();
			st.execute(sql1);
			rst = st.executeQuery(sql);
			String s = null;
			while(rst.next()){
				Clob clob = rst.getClob(1);
				String str = oracleClob2Str(clob);
				s = str;
				s = str.replace(") USAGE QUEUE",") ");//去掉建表语句最后面的 USAGE QUEUE

			}
			//String createTableSql = strBuf.append("CREATE TABLE \"").append(targetOwner).append("\".\"").append(tgtTableName).append("\"").append(s).toString();
			String createTableSql = s.replace(srcTableOwner+"."+srcTableName, targetOwner+"."+tgtTableName).replace("\""+srcTableOwner+"\".\""+srcTableName+"\"", "\""+targetOwner+"\".\""+tgtTableName+"\"");

			createTableSql = createTableSql + ";";
			//查询表注释
			String tableComments = "select comments from all_tab_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(tableComments);
			while(rst.next()){
				if(null!=rst.getString("comments")){
					createTableSql = createTableSql +"comment on table \""+targetOwner+"\".\""+tgtTableName+"\" is '"+rst.getString("comments").replace("'","''").replace(";", "；")+"';";
				}
			}
			//查询列注释
			String columnComments = "select COLUMN_NAME cols,COMMENTS from all_col_comments where OWNER='"+srcTableOwner+"' and table_name='"+srcTableName+"'";
			rst=st.executeQuery(columnComments);
			while(rst.next()){
				if(null!=rst.getString("cols") && null!=rst.getString("COMMENTS"))
					createTableSql = createTableSql +"comment on column \""+targetOwner+"\".\""+tgtTableName+"\".\""+rst.getString("cols")+"\" is '"+rst.getString("COMMENTS").replace("'","''").replace(";", "；")+"';";
			}
			return createTableSql;
		} catch (SQLException e) {
			e.printStackTrace();
			throw new SQLException(e);
			//return null;
		} catch (Exception e) {
			e.printStackTrace();
			throw new Exception(e);
		}finally{
			try {
				if(st != null)
					st.close();
				if(rst != null)
					rst.close();
			} catch (Exception e2) {
				e2.printStackTrace();
			}
		}

	}
}
