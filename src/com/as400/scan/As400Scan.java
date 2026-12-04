package com.as400.scan;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import com.as400.utils.As400Broker;
import com.core.pool.ThreadPool;
import com.core.scan.AbstractScanTask;
import com.core.utils.RetMsg;
import com.core.utils.UbLogUtils;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.entity.ScanResults;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.vo.ScanResultsBean;

public class As400Scan extends AbstractScanTask {

	
	private static Logger logger = Logger.getLogger(As400Scan.class);  
	
	private ThreadPool scanThreadPool = null;
	
	private ScanTask scanTask;

	private Users users;
	
	private SourceTargetDef sourceTargetDef;
	
	
	public As400Scan(ThreadPool pool,ScanTask task,Users user,SourceTargetDef sourceTargetDef){
		this.scanThreadPool = pool;
		this.scanTask = task;
		this.users = user;
		this.sourceTargetDef = sourceTargetDef;
	}
	
   public void run(){

	  logger.info("As400Scan扫描开始！！");
	  RetMsg retMsg = gotoScan(this.scanTask, this.users,this.sourceTargetDef,"DB",this.scanThreadPool);
	  
	  String retCode = retMsg.getRetCode();
	  String retMessage = retMsg.getRetMessage();
	  
	  if("0000".equalsIgnoreCase(retCode) || "0001".equalsIgnoreCase(retCode)){//扫描成功,将扫描结果插入数据
		  //判断是否入400 TMFLDCA表 [Y入,其他不入]
		  if("Y".equalsIgnoreCase(ParamUtil.getParamValue("INSERTTMFLDCAMASK"))){//插入TMFLDCA表
			  ScanResultsMapper scanResdm = (ScanResultsMapper)SpringUtil.getBean("scanResultsMapper");
			  //获取扫描结果中的用户名,表名
			  List<ScanResults> scanResults = scanResdm.getScanResultOwnerAndNameByScanTaskId(scanTask.getScanTaskId());
			  if(null==scanResults || scanResults.size()==0){
				  logger.info("As400Scan扫描结束！！结果："+retCode+";"+retMessage);
				  return;
			  }
			  //获取源的连接
			  As400Broker ob=new As400Broker();
			  Connection conn=null;
			  Statement st=null;
			  ResultSet rs=null;
			  try {
				  conn = ob.getAs400ConnById(sourceTargetDef.getSourceTargetId());
				  st=conn.createStatement();
				  String strTableName="";
				  String strTableOwner="";
				  //获取源表的schema
				  String schemaName=ParamUtil.getParamValue("AS400SCHEMANAME");
				  //删除原临时表记录
				  String del_sql="delete from "+schemaName+".TMFLDCA";
				  st.execute(del_sql);
				  
				  for (ScanResults scanResult : scanResults) {
					  Map<String,String> map=new HashMap<String, String>();
					  Map<String,String> charMap=new HashMap<String, String>();
					  strTableOwner=scanResult.getTableOwner();
					  strTableName=scanResult.getTableName();
					  String sql = "select column_name resultValue1,system_column_name resultValue2,data_type dtype from qsys2.syscolumns where system_table_name='"+strTableName.toUpperCase().trim()+"' and table_schema='"+strTableOwner.toUpperCase().trim()+"'";
					  rs = st.executeQuery(sql);
					  //将列名和系统列名放入map
					  while(rs.next()){
						  map.put(rs.getString("resultValue1"), rs.getString("resultValue2"));
						  charMap.put(rs.getString("resultValue1"), rs.getString("dtype"));
					  }
					  //查询扫描结果中所有敏感的信息
					  List<ScanResultsBean> scanResultBeans = scanResdm.getAS400_TMFLDCA_ScanConfResult(scanTask.getScanTaskId(),strTableOwner,strTableName);
					  for (ScanResultsBean scanResultsBean : scanResultBeans) {
						  String columnName=scanResultsBean.getColumnName();
						  String elementName=scanResultsBean.getElementName();
						  //获取系统列名
						  String column = map.get(columnName);
						  
						  if("CHAR".equalsIgnoreCase(charMap.get(columnName))||"VARCHAR".equalsIgnoreCase(charMap.get(columnName))){
							  //只插入 CHAR ,VARCHAR类型
						  }else{
							  continue;
						  }
						  //获取对应算法名称
						  String ruleActualName = DictUtil.dicMap.get("AS400_ELEMENT_ALGORITHM").get(elementName);
						  if(null==ruleActualName){//没有对应算法,跳过本次循环
							  continue;
						  }
						  /**
						   * LABEL ON COLUMN LIBTM0706.TMFLDCA
											( FCFNAME IS '文件名' ,
											FCLNAME IS '库名' ,
											FCCNAME IS '字段名' ,
											FCALGID IS '脱敏算法名' ,
											FCBZ IS '备注' ) ;
						   * */
						  String sqlInsert ="insert into "+schemaName+".TMFLDCA (FCFNAME,FCLNAME,FCCNAME,FCALGID,FCBZ) values ('"+strTableName+"','"+strTableOwner+"','"+column+"', '"+ruleActualName+"','')";
						  st.execute(sqlInsert);
					  }
				  }
			} catch (Exception e) {
				e.printStackTrace();
			}finally{
				try {
					if(null!=conn){
						conn.close();
						conn=null;
					}
					if(null!=rs){
						rs.close();
						rs=null;
					}
					if(null!=st){
						st.close();
						st=null;
					}
				} catch (SQLException e) {
					e.printStackTrace();
				}
			}
		  }
	  }
	  logger.info("As400Scan扫描结束！！结果："+retCode+";"+retMessage);
	  UbLogUtils.insertUbLog(users,String.format("As400[%s],结果[%s];[%s]",scanTask.getScanTaskName(),retCode, retMessage));
   
   }


	


}
