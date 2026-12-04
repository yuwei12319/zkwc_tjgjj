package com.zhhr.service.imp;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.springframework.stereotype.Service;

import com.as400.utils.As400Broker;
import com.zhhr.dao.TaskMapper;
import com.zhhr.entity.Task;
import com.zhhr.service.AS400MaskingResultService;
import com.zhhr.util.ParamUtil;

@Service("as400MaskingResultService")
public class AS400MaskingResultServiceImpl implements AS400MaskingResultService{
	@Resource
	private TaskMapper taskMapper;
	
	@Override
	public List<Map<String, String>> getResults(Map<String,String> params) {
		List<Map<String,String>> list = new ArrayList<Map<String,String>>();
		
		Iterator<String> iterator = params.keySet().iterator();
		StringBuilder condition = new StringBuilder();
		String id = "";
		while(iterator.hasNext()){
			String key = iterator.next();
			String value = params.get(key);
			if("id".equals(key)){
				id = value;
			}else if("fileName".equals(key)){
				condition.append("and JGFNAME like '%"+value+"%'");
			}else if("dbName".equals(key)){
				condition.append("and JGLNAME like '%"+value+"%'");
			}else if("startDate".equals(key)){
				condition.append("and JGKSSJ > '"+value+" 00:00:00'");
			}else if("endDate".equals(key)){
				condition.append("and JGJSSJ <= '"+value+" 23:59:59'");
			}
		}
		
		//根据任务Id查询
		Task task = taskMapper.selectByPrimaryKey(id);
		//获取源表的schema
		String schemaName=ParamUtil.getParamValue("AS400SCHEMANAME");
		//String schemaName = "TZL";
		//Db2Broker ob =new Db2Broker();
		As400Broker ob = new As400Broker();
		Connection conn = null;
		Statement st = null; 
		ResultSet rs = null;
		try {
			conn = ob.getAs400ConnById(task.getSourceId());
			//conn = ob.getDb2ConnById(task.getSourceId());
			String sql = "select JGFNAME,JGLNAME,JGKSSJ,JGJSSJ,JGJLS2 from "+schemaName+".TMCLJGF where 1 = 1 "+condition.toString();
			System.out.println(sql);
			st = conn.createStatement();
			rs = st.executeQuery(sql);
			SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
			while (rs.next()) {
				Map<String,String> map = new HashMap<String, String>();
				map.put("JGFNAME", rs.getString("JGFNAME"));
				map.put("JGLNAME", rs.getString("JGLNAME"));
				if(null != rs.getTimestamp("JGKSSJ")){
					map.put("JGKSSJ", sdf.format(rs.getTimestamp("JGKSSJ")));
				}else{
					map.put("JGKSSJ", null);
				}
				if(null != rs.getTimestamp("JGJSSJ")){
					map.put("JGJSSJ", sdf.format(rs.getTimestamp("JGJSSJ")));
				}else{
					map.put("JGJSSJ", null);
				}
				if(null != rs.getBigDecimal("JGJLS2")){
					map.put("JGJLS2", rs.getBigDecimal("JGJLS2").toString());
				}else{
					map.put("JGJLS2",null);
				}
				list.add(map);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}finally{
			try {
				if(null != conn && !conn.isClosed()){
					conn.close();
				}
				conn = null;
				if(null != rs){
					rs.close();
				}
				rs = null;
				if(null != st){
					st.close();
				}
				st = null;
			} catch (SQLException e) {
				e.printStackTrace();
			}
		}
		return list;
	}
	
}
