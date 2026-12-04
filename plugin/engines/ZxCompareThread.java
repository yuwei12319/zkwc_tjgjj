/**
 * 
 */
package plugin.engines;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.log4j.Logger;

import com.core.utils.ConnectionBroker;
import com.zhhr.dao.ScanResultsMapper;
import com.zhhr.dao.ScanTaskMapper;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.ScanTask;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Task;
import com.zhhr.util.SpringUtil;

/**
 * 需求:抽样5张表的数据,比较脱敏前后数据.(预处理完成后调用)
 * 		1.必须有唯一主键的表
 *      2.展示脱敏列和非脱敏列的数据
 *      3.抽取前100条数据,创建临时表
 * @author lgw
 * @date 2017-4-17 上午10:58:22
 */
public class ZxCompareThread extends Thread{

	private Logger logger = Logger.getLogger(ZxCompareThread.class);
	private String taskId; //任务ID
	
	private Statement stat = null;
	private ResultSet rst = null;
	private Connection conn = null;
	
	public ZxCompareThread(String taskId) {
		super();
		this.taskId  = taskId;
	}
	
	@Override
	public void run() {
		try {
			ConnectionBroker connectionBroker =new ConnectionBroker();
			ScanResultsMapper scanResultsMapper = (ScanResultsMapper) SpringUtil.getBean("scanResultsMapper");
			SourceTargetDefMapper sourceTargetDefMapper = (SourceTargetDefMapper) SpringUtil.getBean("sourceTargetDefMapper");
			TaskMapper taskMapper = (TaskMapper) SpringUtil.getBean("taskMapper");
			ScanTaskMapper scanTaskMapper = (ScanTaskMapper) SpringUtil.getBean("scanTaskMapper");
			
			Map<String,Map<String,String>> ownerMap = new HashMap<String,Map<String,String>>();
			
			Task task = taskMapper.selectByPrimaryKey(taskId);
			String scanTaskId = task.getScanTaskId();
			String sourceTargetId = task.getSourceId();
			SourceTargetDef sourceTargetDef = sourceTargetDefMapper.selectByPrimaryKey(sourceTargetId);
			String dataBase = sourceTargetDef.getDataBase();
			
			ScanTask scanTask = scanTaskMapper.selectByPrimaryKey(scanTaskId);
			String tabowners = scanTask.getTabowners();
			try {
				conn = connectionBroker.makeConnection(sourceTargetId, "");
			} catch (Exception e) {
				logger.info("[ZxCompareThread.java] 数据库连接异常!");
				e.printStackTrace();
			}
			
			String[] split = tabowners.split(",");
			
			if(dataBase.equals("DB2")){
				stat = conn.createStatement();
				int count = 0;
				String sql = "";
				for(int i=0;i<split.length;i++){
					String tableOwner = split[i];
				
					List<Map<String,String>> list = scanResultsMapper.selectMaskTable(tableOwner,scanTaskId);
					if(list != null && list.size()>0){
						Map<String,String> tableMap = new HashMap<String,String>();
						for (Map<String, String> map : list) {
							if(count >= 5){
								break;
							}
							boolean flag = false;
							String tableName = map.get("tableName");
							//BD2查询主键
							sql = "select A.TABNAME, B.COLNAME  from syscat.tabconst A ,SYSCAT.KEYCOLUSE B "+
							      "WHERE A.CONSTNAME = B.CONSTNAME AND A.TABNAME = B.TABNAME AND  A.TYPE='P' AND A.TABNAME= '"+tableName+"'";
							rst = stat.executeQuery(sql);
							while(rst.next()){
								String primaryKey = rst.getString("COLNAME");
								if(flag){
									tableMap.remove(tableName);
									count--;
									break;
								}else{
									tableMap.put(tableName, primaryKey);
									flag = true;
									count++;
								}
							}
						}
						ownerMap.put(tableOwner, tableMap);
					}
				}
					
					//创建备份表
					Set<String> keySet = ownerMap.keySet();
					for (String key : keySet) {
						Map<String, String> tabMap = ownerMap.get(key); //key tableOwner tabMap 键:表主键,值:表名
						Set<String> keySet2 = tabMap.keySet();
						for (String key2 : keySet2) {
							String pk = tabMap.get(key2); //键 表名 值 主键
							try {
								sql = "DROP TABLE \""+key+"\".\""+key2+"_"+taskId+"\"";
								stat.execute(sql);
								try {
									sql = "create table \""+key+"\".\""+key2+"_"+taskId+"\" as ( select * from \""+key+"\".\""+key2+"\" )definition only";
									stat.execute(sql);
									sql = "INSERT INTO \""+key+"\".\""+key2+"_"+taskId+"\" ( SELECT * FROM \""+key+"\".\""+key2+"\" FETCH FIRST 100 ROWS ONLY)";
									stat.execute(sql);
//									sql = "alter table \""+key+"\".\""+key2+"_COPY\" add primary key ("+pk+")";
//									stat.execute(sql);
								} catch (Exception e) {
									logger.info("[ZxcompareThread.java] 创建备份表失败!"+key2);
									e.printStackTrace();
								}
							} catch (Exception e1) {
								try {
									sql = "create table \""+key+"\".\""+key2+"_"+taskId+"\" as ( select * from \""+key+"\".\""+key2+"\" )definition only";
									stat.execute(sql);
									sql = "INSERT INTO \""+key+"\".\""+key2+"_"+taskId+"\" ( SELECT * FROM \""+key+"\".\""+key2+"\" FETCH FIRST 100 ROWS ONLY)";
									stat.execute(sql);
//									sql = "alter table \""+key+"\".\""+key2+"_COPY\" add primary key ("+pk+")";
//									stat.execute(sql);
								} catch (Exception e) {
									logger.info("[ZxcompareThread.java] 创建备份表失败!"+key2);
									e.printStackTrace();
								}
							}
						}
					}
				
			}else if(dataBase.equals("AS400")){

			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			
			try {
				if(conn != null)
					conn.close();
				if(stat != null)
					stat.close();
				if(rst != null)
					rst.close();
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
	
	}
}
