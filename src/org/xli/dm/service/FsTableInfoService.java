package org.xli.dm.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.apache.ibatis.session.SqlSession;
import org.apache.log4j.Logger;
import org.xli.mapper.FstableInfo;

import com.zhhr.dao.FstableinfoMapper;
import com.zhhr.util.SpringUtil;

public class FsTableInfoService {
	
	@Resource
	private static FstableinfoMapper fstableinfo;
	
	
	private static Logger logger = Logger.getLogger(FsTableInfoService.class);

	public static void insertAll(String taskId,String user,List<FstableInfo> fstableInfos) {
		
		fstableinfo = (FstableinfoMapper) SpringUtil.getBean("fstableinfoMapper");
		
		try {
			Map par = new HashMap();
			par.put("taskId", taskId);
			par.put("user", user);
			//sqlSession.delete("delete", par);
			fstableinfo.delete(par);
			logger.info(fstableInfos);
			if(fstableInfos != null){
				for(FstableInfo fstableInfo:fstableInfos){
					
					//System.out.println("前==:"+fstableInfo.getUser());
					fstableInfo.setUser(user);
					//System.out.println("后==:"+fstableInfo.getUser());
					fstableinfo.insert(fstableInfo);
				}
			}
		} catch (Exception e) {
			logger.error(e.toString(),e);
		}finally{
		}
	}
	
	public static void insertByFatherTable(String taskId,String user,String fatherTableName,List<FstableInfo> fstableInfos) {
		fstableinfo = (FstableinfoMapper) SpringUtil.getBean("fstableinfoMapper");
		try {
			Map par = new HashMap();
			par.put("taskId", taskId);
			par.put("user", user);
			par.put("ftable", fatherTableName);
			fstableinfo.delete(par);
			if(fstableInfos != null){
				for(FstableInfo fstableInfo:fstableInfos){
					fstableinfo.insert(fstableInfo);
				}
			}
		} catch (Exception e) {
			logger.error(e.toString(),e);
		}finally{
		}
	}
	
	public static void insertBySonTable(String taskId,String user,String sonTableName,List<FstableInfo> fstableInfos) {
		fstableinfo = (FstableinfoMapper) SpringUtil.getBean("fstableinfoMapper");
		try {
			Map par = new HashMap();
			par.put("taskId", taskId);
			par.put("user", user);
			par.put("stable", sonTableName);
		//	System.out.println("taskId=:"+taskId+"||user=:"+user+"||stable=:"+sonTableName);
		//	fstableinfo.delete(par);
			if(fstableInfos != null){
				for(FstableInfo fstableInfo:fstableInfos){
					fstableinfo.insert(fstableInfo);
				}
			}
		} catch (Exception e) {
			logger.error(e.toString(),e);
		}finally{
		}
	}
	
	public static void main(String[] args)  {
		List<FstableInfo> fstableInfos = new ArrayList<FstableInfo>();
		FstableInfo fi = new FstableInfo();
		fi.setFtable("A24003_BI_INT_ITEM_YYYYMMDD");
		fi.setRemark("子表缺少列qwe123");
		fi.setStable("a24003_bi_int_item_20171214");
		fi.setTaskId("16");
		fi.setUser("test_source");
		fstableInfos.add(fi);
		insertAll("16","test_source",fstableInfos);
//		insertByFatherTable("16","test_source","A24003_BI_INT_ITEM_YYYYMMDD",null);
//		insertBySonTable("16","test_source","a24003_bi_int_item_20171214",null);
	}
	
}
