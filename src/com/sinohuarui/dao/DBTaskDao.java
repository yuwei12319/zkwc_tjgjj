package com.sinohuarui.dao;

import java.io.IOException;
import java.sql.SQLException;   
import java.sql.Statement;   
import java.sql.Connection;   
import java.sql.DriverManager;   
import java.sql.ResultSet;   
import java.util.ArrayList;   
import java.util.List;   
import java.util.Properties;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;

import com.sinohuarui.action.LadpAction;
import com.sinohuarui.model.DBTask;
import com.zhhr.controller.sys.UsersController;
   
public class DBTaskDao {   
       
       
    private Statement stmt = null;   
       
    private  ResultSet rs = null;   
       
    private Connection conn = null; 
    
    private static Properties systemProps = new Properties();
    
    private static final Logger logger = Logger.getLogger(LadpAction.class);  
       
    public DBTaskDao(){   
    	try {
			systemProps.load(this.getClass().getResourceAsStream("/system.properties"));
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }   
       
    public void getConnection(){   
        try{   
            Class.forName("com.mysql.jdbc.Driver").newInstance();    
            String url=systemProps.getProperty("db_url"); //orcl为数据库的SID    
            String user=systemProps.getProperty("db_user");    
            String password=systemProps.getProperty("db_password");    
            conn= DriverManager.getConnection(url,user,password);    
            conn.setAutoCommit(false);
        }catch (Exception e) {   
        	logger.error(e);
            System.out.println(e);   
        }   
    }   
       
    /**
     * 添加数据操作任务
     * @param dbTask
     * @return
     * @throws SQLException
     */
    public int saveDBTask(DBTask dbTask) throws SQLException{   
        String sql="insert into NEW_DB_TASK(TASKID,TASKNAME,STATE,TYPE,CMD,FILEPATH,LOGPATH,DBUSER,DBPASSWORD,APPUSER,IP,PORT,SERVICENAME,AUTORADOMCODE,VERIFYCODE,CREATETIME) values('"+
        		dbTask.getTaskId()+"','"+dbTask.getTaskName()+"',"+dbTask.getState()+","+dbTask.getType()+",'"+dbTask.getCmd()+"','"+dbTask.getFilePath()+"','"+dbTask.getLogPath()+"','"+
        		dbTask.getDbUser()+"','"+dbTask.getDbPassword()+"','"+dbTask.getAppUser()+"','"+dbTask.getIp()+"','"+dbTask.getPort()+"','"+dbTask.getServiceName()+"','"+
        		dbTask.getAutoRadomCode()+"','"+dbTask.getVerifyCode()+"','"+dbTask.getCreateTime()+"')";  
        int number = 0 ; 
        getConnection();
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate(sql);   
            conn.commit();   
        }catch(Exception e){   
        	logger.error(e);
            conn.rollback();   
            number = 0 ;   
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return number;  
    }
    
    /**
     * 更新数据操作任务
     * @param dbTask
     * @return
     * @throws SQLException
     */
    public int updateDBTask(DBTask dbTask) throws SQLException{   
    	String sql="update NEW_DB_TASK set STATE="+dbTask.getState()+",STARTTIME='"+dbTask.getStartTime()+"',ENDTIME='"+
    			dbTask.getEndTime()+"',MESSAGE='"+dbTask.getMessage()+"' where TASKID='"+dbTask.getTaskId()+"'";  
        int number = 0 ; 
        getConnection();
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate(sql);   
            conn.commit();   
        }catch(Exception e){   
        	logger.error(e);
            conn.rollback();   
            number = 0 ;   
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return number;   
    }
    
    /**
     * 任务列表分页
     * @param page
     * @param rows
     * @param taskName
     * @param taskType
     * @param taskState
     * @param startTime
     * @param endTime
     * @return
     */
    public List<DBTask> getDBTaskListByPage(String page, String rows,String taskName,String taskType,String taskState,String startTime,String endTime){   
        List<DBTask> list = new ArrayList<DBTask>();  
        int currentpage = Integer.parseInt((page == null || page == "0") ? "1": page);//第几页
        int pagesize = Integer.parseInt((rows == null || rows == "0") ? "10": rows);//每页多少行
        String where="1=1";
        if(StringUtils.isNotEmpty(taskName)){
        	where+=" and task.TASKNAME like '%"+taskName+"%'";
        }
        if(StringUtils.isNotEmpty(taskType)){
        	where+=" and task.TYPE = "+taskType;
        }
        if(StringUtils.isNotEmpty(taskState)){
        	where+=" and task.STATE = "+taskState;
        }
        if(StringUtils.isNotEmpty(startTime)){
        	where+=" and TO_DATE(task.STARTTIME,'YYYY-MM-DD') >= TO_DATE('"+ startTime + "','YYYY-MM-DD')";
        }
        if(StringUtils.isNotEmpty(endTime)){
        	where+=" and TO_DATE(task.ENDTIME,'YYYY-MM-DD') <= TO_DATE('"+ endTime + "','YYYY-MM-DD')";
        }
        
        int start = pagesize * (currentpage-1);  
        int end = pagesize * currentpage; 
        getConnection();
        try {   
            stmt = conn.createStatement();   
            String sql="SELECT tt.* FROM " +
            		" (SELECT @rownum:=@rownum+1 rownum,ta.* FROM " +
            		" (SELECT @rownum:=0,task.* FROM NEW_DB_TASK task where "+where+" order by task.CREATETIME desc) ta ) tt " +
            		" WHERE tt.rownum>=" + start + " AND tt.rownum<" + end;
            rs = stmt.executeQuery(sql);   
            while (rs.next()) {   
            	DBTask t = new DBTask();   
                t.setId(rs.getLong("ID"));   
                t.setTaskId(rs.getString("TASKID")); 
                t.setTaskName(rs.getString("TASKNAME"));
                
                t.setState(rs.getInt("STATE")); 
                t.setType(rs.getInt("TYPE"));
                t.setCmd(rs.getString("CMD"));
                t.setFilePath(rs.getString("FILEPATH"));
                t.setLogPath(rs.getString("LOGPATH"));
                t.setMessage(rs.getString("MESSAGE"));
                
                t.setStartTime(rs.getString("STARTTIME"));
                t.setEndTime(rs.getString("ENDTIME"));
                t.setCreateTime(rs.getString("CREATETIME"));
                
                t.setDbUser(rs.getString("DBUSER"));
                t.setAppUser(rs.getString("APPUSER"));
                t.setIp(rs.getString("IP"));
                t.setPort(rs.getString("PORT"));
                t.setServiceName(rs.getString("SERVICENAME"));
                
                t.setAutoRadomCode(rs.getString("AUTORADOMCODE"));
                t.setVerifyCode(rs.getString("VERIFYCODE"));
                
                list.add(t);   
            }   
        } catch (SQLException e) {   
            list = null ;   
            e.printStackTrace();   
            logger.error(e);
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return list;   
    } 
    
    public DBTask getDBTaskByTaskId(String taskId){   
    	DBTask t =null;  
        getConnection();
        try {   
            stmt = conn.createStatement();   
            String sql="select task.* from NEW_DB_TASK task where task.TASKID = '"+taskId+"'";
            rs = stmt.executeQuery(sql);   
            while (rs.next()) {   
            	t = new DBTask();
                t.setId(rs.getLong("ID"));   
                t.setTaskId(rs.getString("TASKID")); 
                t.setTaskName(rs.getString("TASKNAME"));
                
                t.setState(rs.getInt("STATE")); 
                t.setType(rs.getInt("TYPE"));
                t.setCmd(rs.getString("CMD"));
                t.setFilePath(rs.getString("FILEPATH"));
                t.setLogPath(rs.getString("LOGPATH"));
                t.setMessage(rs.getString("MESSAGE"));
                
                t.setStartTime(rs.getString("STARTTIME"));
                t.setEndTime(rs.getString("ENDTIME"));
                t.setCreateTime(rs.getString("CREATETIME"));
                
                t.setAppUser(rs.getString("APPUSER"));
                t.setIp(rs.getString("IP"));
                t.setPort(rs.getString("PORT"));
                t.setServiceName(rs.getString("SERVICENAME"));
                
                t.setAutoRadomCode(rs.getString("AUTORADOMCODE"));
                t.setVerifyCode(rs.getString("VERIFYCODE"));
            }   
        } catch (SQLException e) {   
            e.printStackTrace();   
            logger.error(e);
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return t;   
    } 
    
    // 统计一共有多少数据
    public long getDBTaskTotal(String taskName,String taskType,String taskState,String startTime,String endTime){
    	String where="1=1";
        if(StringUtils.isNotEmpty(taskName)){
        	where+=" and task.TASKNAME like '%"+taskName+"%'";
        }
        if(StringUtils.isNotEmpty(taskType)){
        	where+=" and task.TYPE = "+taskType;
        }
        if(StringUtils.isNotEmpty(taskState)){
        	where+=" and task.STATE = "+taskState;
        }
        if(StringUtils.isNotEmpty(startTime)){
        	where+=" and TO_DATE(task.STARTTIME,'YYYY-MM-DD') >= TO_DATE('"+ startTime + "','YYYY-MM-DD')";
        }
        if(StringUtils.isNotEmpty(endTime)){
        	where+=" and TO_DATE(task.ENDTIME,'YYYY-MM-DD') <= TO_DATE('"+ endTime + "','YYYY-MM-DD')";
        }
    	getConnection();
        try {   
            stmt = conn.createStatement();   
            rs = stmt.executeQuery("select COUNT(task.ID) AS CT from NEW_DB_TASK task where "+where);   
            rs.next();
            return rs.getLong("CT");
        } catch (SQLException e) {   
            e.printStackTrace();   
            logger.error(e);
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return 0;  
    }

    
    /**
     * 通过id删除任务
     * @param id
     * @return
     */
    public int deleteDBTask(String id){   
    	getConnection();
        int number = 0 ;   
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate("delete from NEW_DB_TASK where ID="+id);   
            conn.commit();   
        }catch(Exception e){   
        	logger.error(e);
            try {
				conn.rollback();
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
				logger.error(e1);
				e1.printStackTrace();
			}   
            number = 0 ;   
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return number;   
    }   
       
    public void close(Connection conn , Statement stmt, ResultSet rs){   
        try{   
            if(rs != null){   
                rs.close();   
                rs = null ;   
            }   
            if(stmt != null){   
                stmt.close();   
                stmt = null ;   
            }   
            if(conn != null){   
                conn.close();   
                conn = null;   
            }   
               
        }catch(Exception e){   
        	logger.error(e);
            System.out.println(e);   
        }   
    }   
       
} 
