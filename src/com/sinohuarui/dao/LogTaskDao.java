package com.sinohuarui.dao;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.apache.commons.lang.StringUtils;

import com.sinohuarui.model.LogTask;
   
public class LogTaskDao {   
       
       
    private Statement stmt = null;   
       
    private  ResultSet rs = null;   
       
    private Connection conn = null; 
    
    private static Properties systemProps = new Properties();
       
    public LogTaskDao(){   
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
            e.printStackTrace();   
        }   
    }   
       
    /**
     * 添加数据操作任务
     * @param dbTask
     * @return
     * @throws SQLException
     */
    public int saveLogTask(LogTask logTask) throws SQLException{   
        String sql="insert into NEW_LOG_TASK(TASKID,TASKNAME,STATE,PATH,USERNAME,FILESNAME,KEYVALUES,CREATETIME) values('"+
        		logTask.getTaskId()+"','"+logTask.getTaskName()+"',"+logTask.getState()+",'"+logTask.getPath()+"','"+logTask.getUserName()+"','"+
        		logTask.getFilesName()+"','"+logTask.getKeyValues()+"','"+logTask.getCreateTime()+"')";  
        int number = 0 ; 
        System.out.println(sql);
        getConnection();
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate(sql);   
            conn.commit();   
        }catch(Exception e){   
        	e.printStackTrace();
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
    public int updateLogTask(LogTask logTask) throws SQLException{   
    	String sql="update NEW_LOG_TASK set STATE="+logTask.getState()+",STARTTIME='"+logTask.getStartTime()+"',ENDTIME='"+
    			logTask.getEndTime()+"' where TASKID='"+logTask.getTaskId()+"'";  
        int number = 0 ; 
        getConnection();
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate(sql);   
            conn.commit();   
        }catch(Exception e){   
        	e.printStackTrace();   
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
    public List<LogTask> getLogTaskListByPage(String page, String rows,String taskName,String taskState,String startTime,String endTime){   
        List<LogTask> list = new ArrayList<LogTask>();  
        int currentpage = Integer.parseInt((page == null || page == "0") ? "1": page);//第几页
        int pagesize = Integer.parseInt((rows == null || rows == "0") ? "10": rows);//每页多少行
        String where="1=1";
        if(StringUtils.isNotEmpty(taskName)){
        	where+=" and task.TASKNAME like '%"+taskName+"%'";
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
        int end = pagesize * currentpage+1 ; 
        getConnection();
        try {   
            stmt = conn.createStatement();   
//            String sql="select * from (select ROWNUM as rn,task.* from NEW_LOG_TASK task where "+where+" order by task.CREATETIME desc) WHERE rn>=" + start + " AND rn<" + end;
            String sql = " SELECT tt.* FROM " +
            		" (SELECT @rownum:=@rownum+1 rownum,ta.* FROM " +
            		" (SELECT @rownum:=0,task.* FROM NEW_LOG_TASK task where "+where+" order by task.CREATETIME desc) ta ) tt " +
            		" WHERE tt.rownum>=" + start + " AND tt.rownum<" + end;
            rs = stmt.executeQuery(sql);   
            while (rs.next()) {   
            	LogTask logTask= new LogTask();   
            	logTask.setId(rs.getLong("ID"));   
            	logTask.setTaskId(rs.getString("TASKID")); 
            	logTask.setTaskName(rs.getString("TASKNAME"));
            	logTask.setPath(rs.getString("PATH"));
            	logTask.setUserName(rs.getString("USERNAME"));
            	logTask.setFilesName(rs.getString("filesName"));
            	logTask.setKeyValues(rs.getString("keyValues"));
            	logTask.setState(rs.getInt("STATE")); 
                
            	logTask.setStartTime(rs.getString("STARTTIME"));
            	logTask.setEndTime(rs.getString("ENDTIME"));
            	logTask.setCreateTime(rs.getString("CREATETIME"));
                list.add(logTask);   
            }   
        } catch (SQLException e) {   
            list = null ;   
            e.printStackTrace();   
        }finally{   
            this.close(conn, stmt, rs);   
        }   
        return list;   
    } 
    
    
    // 统计一共有多少数据
    public long getLogTaskTotal(String taskName,String taskState,String startTime,String endTime){
    	String where="1=1";
        if(StringUtils.isNotEmpty(taskName)){
        	where+=" and task.TASKNAME like '%"+taskName+"%'";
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
            rs = stmt.executeQuery("select COUNT(task.ID) AS CT from NEW_LOG_TASK task where "+where);   
            rs.next();
            return rs.getLong("CT");
        } catch (SQLException e) {   
            e.printStackTrace();   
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
    public int deleteLogTask(String id){   
    	getConnection();
        int number = 0 ;   
        try{   
            stmt = conn.createStatement();   
            number = stmt.executeUpdate("delete from NEW_LOG_TASK where ID="+id);   
            conn.commit();   
        }catch(Exception e){   
            try {
				conn.rollback();
			} catch (SQLException e1) {
				// TODO Auto-generated catch block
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
            e.printStackTrace();   
        }   
    }   
       
} 
