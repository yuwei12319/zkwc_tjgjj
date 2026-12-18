package com.zhhr.controller.data;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import plugin.util.Constant;
import plugin.util.Helper;

import com.core.utils.ConnectionBroker;
import com.core.utils.ContantsUtils;
import com.core.utils.StringEncrypter;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.dao.ParametersMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.entity.Users;
import com.zhhr.service.ScanResultsService;
import com.zhhr.service.SourceTargetDefService;
import com.zhhr.util.DictUtil;
import com.zhhr.util.ParamUtil;
import com.zhhr.util.SpringUtil;
import com.zhhr.util.UUIDUtil;
import com.zhhr.vo.DbLink;
import com.zhhr.vo.ScanResultCountVo;

@Controller
@RequestMapping("/data/hdst")
public class SourceTargetDefController extends BaseController {
	
	public static Logger logger = Logger.getLogger(SourceTargetDefController.class);

	private static final long serialVersionUID = 1L;
	@Resource
	private SourceTargetDefService hdSourceTargetDefService;

	@Resource
	private ScanResultsService scanResultsService;

	@Resource
	private com.zhhr.service.DataSourceSyncService dataSourceSyncService;

	/**
	 * 数据源同步：从外部系统拉取数据源清单，按 名称+IP+数据库类型 增量更新
	 */
	@RequestMapping("/syncSource")
	public void syncSource() {
		try {
			Users user = super.getLoginUser();
			Map<String, Object> result = dataSourceSyncService.syncFromExternal(user.getUserId());
			this.easyui_outJson(result);
		} catch (Exception e) {
			logger.error("数据源同步异常", e);
			this.easyui_outJsonByErrorMsg("同步异常: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
		}
	}
	/**
	 * 分页数据库源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourceDbPage")
	public void getSourceDbPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
		
		Users users = super.getLoginUser();
		
		
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getSourceDbPage(name,users.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 分页文件源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourceFilePage")
	public void getSourceFilePage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
	 
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getSourceFilePage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}	
	
	/**
	 * 分页文件源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourceSftpFilePage")
	public void getSourceSftpFilePage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
	 
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getSourceSftpFilePage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}	
	
	/**
	 * 分页HDFS源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourceHdfsPage")
	public void getSourceHdfsPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
	 
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getSourceHdfsPage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}		
	/**
	 * 分页查询
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getTargetDbPage")
	public void getTargetDbPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
		
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getTargetDbPage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	/**
	 * 分页查询
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getTargetFilePage")
	public void getTargetFilePage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
		
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getTargetFilePage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	
	/**
	 * 分页查询目标
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getTargetSftpFilePage")
	public void getTargetSftpFilePage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
		
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getTargetSftpFilePage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	
	/**
	 * 分页HDFS目标
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getTargetHdfsPage")
	public void getTargetHdfsPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		PageHelper.startPage(page, rows);
	 
		Users user = super.getLoginUser();
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getTargetHdfsPage(name,user.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}		
	/**
	 * 通过Id查询
	 * @param id
	 */
	@RequestMapping("/selectSourceTargetById") 
	public void selectSourceTargetById(@RequestParam(required=true,defaultValue="") String id){
		SourceTargetDef hdSourceTargetDef = hdSourceTargetDefService.selectByPrimaryKey(id);
		this.easyui_outJson(hdSourceTargetDef);
	}	
	  
	/**
	 * 添加源  
	 * @param hdSourceTargetDef
	 */
	@RequestMapping("/addSource") 
	public void addSource(SourceTargetDef hdSourceTargetDef){
		try{
			hdSourceTargetDef.setBusinessType("SOURCE");
			//测试连接DB
			if(hdSourceTargetDef.getMediaType().equals("DB")){
				DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00") 
						&& hdSourceTargetDef.getMediaType().equals("DB")){
							this.easyui_outJson(dbLink);
							return;
				}
				ConnectionBroker connectionBroker = new ConnectionBroker();
				
				long atr1 = connectionBroker.getSequence("HD_SOURCE_TARGET_DEF",1);//编目名称
				
				hdSourceTargetDef.setAttribute1("NO"+atr1);
				
				this.createCatalog(hdSourceTargetDef);
			}
			//测试连接FILE
			if(hdSourceTargetDef.getMediaType().equals("FILE") || hdSourceTargetDef.getMediaType().equals("SFTP")){
				DbLink dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}	
			//测试连接HDFS
			if(hdSourceTargetDef.getMediaType().equals("HDFS")){
				DbLink dbLink = hdSourceTargetDefService.linkHdfs(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}				
			hdSourceTargetDef.setSourceTargetId(UUIDUtil.getUUID());
			
			Users user = (Users) session.getAttribute("user");
			
			hdSourceTargetDef.setCreatedBy(user.getUserId());
			hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
			
			Date date = new Date();
			hdSourceTargetDef.setCreationDate(date);
			hdSourceTargetDef.setLastUpdateDate(date);
			
			
		//	SourceTargetDef hstd = hdSourceTargetDefService.selectByNameBusinessMedia(hdSourceTargetDef.getName(),
		//			hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());
			
			/*SourceTargetDef hstd =hdSourceTargetDefService.selectBySystemId(hdSourceTargetDef.getAttribute2(), hdSourceTargetDef.getBusinessType(), hdSourceTargetDef.getMediaType(), hdSourceTargetDef.getSourceTargetId());
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("数据源名称已经存在！");
				return;
			}*/
			
			SourceTargetDef hstd = hdSourceTargetDefService.selectByName(hdSourceTargetDef.getName(),
					hdSourceTargetDef.getBusinessType(),hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());			
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("数据源名称已经存在！");
				return;
			}
		  	int flag = hdSourceTargetDefService.insertSelective(hdSourceTargetDef);
			if(1==flag){
				this.easyui_outJsonByMsg("增加成功");
				return;
			}
			else{
				this.easyui_outJsonByErrorMsg("增加失败");
				return;
			 
			}
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	
	/**
	 * 添加目标
	 * @param hdSourceTargetDef
	 */
	@RequestMapping("/addTarget") 
	public void addTarget(SourceTargetDef hdSourceTargetDef){
		try{
			hdSourceTargetDef.setBusinessType("TARGET");
			//测试连接DB
			if(hdSourceTargetDef.getMediaType().equals("DB")){
				DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
				
				ConnectionBroker connectionBroker = new ConnectionBroker();
				
				long atr1 = connectionBroker.getSequence("HD_SOURCE_TARGET_DEF",1);//编目名称
				
				hdSourceTargetDef.setAttribute1("NO"+atr1);
				
				this.createCatalog(hdSourceTargetDef);
				
			}
			//测试连接FILE
			if(hdSourceTargetDef.getMediaType().equals("FILE") || hdSourceTargetDef.getMediaType().equals("SFTP")){
				DbLink dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}
			//测试连接HDFS
			if(hdSourceTargetDef.getMediaType().equals("HDFS")){
				DbLink dbLink = hdSourceTargetDefService.linkHdfs(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}				
			hdSourceTargetDef.setSourceTargetId(UUIDUtil.getUUID());
			
			Users user = (Users) session.getAttribute("user");
			
			hdSourceTargetDef.setCreatedBy(user.getUserId());
			hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
			
			Date date = new Date();
			hdSourceTargetDef.setCreationDate(date);
			hdSourceTargetDef.setLastUpdateDate(date);
			
			SourceTargetDef hstd = hdSourceTargetDefService.selectByNameBusinessMedia(hdSourceTargetDef.getName(),
				hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("名称已经存在！");
				return;
			}
		  	int flag = hdSourceTargetDefService.insertSelective(hdSourceTargetDef);
			if(1==flag){
				this.easyui_outJsonByMsg("增加成功");
			}
			else{
				this.easyui_outJsonByErrorMsg("增加失败");
			 
			}
		}catch(Exception e){
			e.printStackTrace();
		}
	}	
	/**
	 * 修改源  	
	 * @param hdSourceTargetDef
	 */
	@RequestMapping("/updateSource") 
	public void updateSource(SourceTargetDef hdSourceTargetDef) {
		try{
			hdSourceTargetDef.setBusinessType("SOURCE");
			//测试连接DB
			if(hdSourceTargetDef.getMediaType().equals("DB")){
				DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
				
				String sourceTargetId = hdSourceTargetDef.getSourceTargetId();
				
				
				SourceTargetDef sourceTargetDef =hdSourceTargetDefService.selectByPrimaryKey(sourceTargetId);
			//	System.out.println("1111sourceTargetDef.getAttribute1()==:"+sourceTargetDef.getAttribute1());
				if(null == sourceTargetDef.getAttribute1() || "".equals(sourceTargetDef.getAttribute1().trim())){
				
					ConnectionBroker connectionBroker = new ConnectionBroker();
					long atr1 = connectionBroker.getSequence("HD_SOURCE_TARGET_DEF",1);//编目名称
					
					hdSourceTargetDef.setAttribute1("NO"+atr1);
					
				}else{
					hdSourceTargetDef.setAttribute1(sourceTargetDef.getAttribute1());
					
				}
				
				this.createCatalog(hdSourceTargetDef);	
				
			}
			
			//测试连接FILE
			if(hdSourceTargetDef.getMediaType().equals("FILE") || hdSourceTargetDef.getMediaType().equals("SFTP")){
				DbLink dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}
			//测试连接HDFS
			if(hdSourceTargetDef.getMediaType().equals("HDFS")){
				DbLink dbLink = hdSourceTargetDefService.linkHdfs(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}			
			Users user = (Users) session.getAttribute("user");
			
			hdSourceTargetDef.setCreatedBy(user.getUserId());
			hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
			
			Date date = new Date();
			hdSourceTargetDef.setCreationDate(date);
			hdSourceTargetDef.setLastUpdateDate(date);
			
			
			SourceTargetDef hstd = hdSourceTargetDefService.selectByName(hdSourceTargetDef.getName(),
					hdSourceTargetDef.getBusinessType(),hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());			
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("数据源名称已经存在！");
				return;
			}
			/*SourceTargetDef hstd = hdSourceTargetDefService.selectBySystemId(hdSourceTargetDef.getAttribute2(),
					hdSourceTargetDef.getBusinessType(),hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());			
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("数据源名称已经存在！");
				return;
			}*/
			
			//System.out.println("2222sourceTargetDef.getAttribute1()==:"+hdSourceTargetDef.getAttribute1());
			int flag=hdSourceTargetDefService.updateByPrimaryKeySelective(hdSourceTargetDef);
			if(1==flag){
				this.easyui_outJsonByMsg("更新成功");	 
			}else{
				this.easyui_outJsonByErrorMsg("更新失败: 源被使用!");
			}
		}catch(Exception e){
			this.easyui_outJsonByErrorMsg("更新失败: "+e.getMessage());
			e.printStackTrace();
		}
	}
	/**
	 * 修改目标  	
	 * @param hdSourceTargetDef
	 */
	@RequestMapping("/updateTarget") 
	public void updateTarget(SourceTargetDef hdSourceTargetDef) {
		try{
			hdSourceTargetDef.setBusinessType("TARGET");
			//测试连接DB
			if(hdSourceTargetDef.getMediaType().equals("DB")){
				DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
				
				String sourceTargetId = hdSourceTargetDef.getSourceTargetId();
				
				SourceTargetDef sourceTargetDef =hdSourceTargetDefService.selectByPrimaryKey(sourceTargetId);
			//	System.out.println("1111sourceTargetDef.getAttribute1()==:"+sourceTargetDef.getAttribute1());
				if(null == sourceTargetDef.getAttribute1() || "".equals(sourceTargetDef.getAttribute1().trim())){
				
					ConnectionBroker connectionBroker = new ConnectionBroker();
					long atr1 = connectionBroker.getSequence("HD_SOURCE_TARGET_DEF",1);//编目名称
					
					hdSourceTargetDef.setAttribute1("NO"+atr1);
					
				}else{
					hdSourceTargetDef.setAttribute1(sourceTargetDef.getAttribute1());
					
				}
				
				this.createCatalog(hdSourceTargetDef);	
			}	
			//测试连接FILE
			if(hdSourceTargetDef.getMediaType().equals("FILE") || hdSourceTargetDef.getMediaType().equals("SFTP")){
				DbLink dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}	
			//测试连接HDFS
			if(hdSourceTargetDef.getMediaType().equals("HDFS")){
				DbLink dbLink = hdSourceTargetDefService.linkHdfs(hdSourceTargetDef);
				if(null!=dbLink.getCode() && !dbLink.getCode().equals("00")){
							this.easyui_outJson(dbLink);
							return;
				}
			}				
			Users user = (Users) session.getAttribute("user");
			
			hdSourceTargetDef.setCreatedBy(user.getUserId());
			hdSourceTargetDef.setLastUpdatedBy(user.getUserId());
			
			Date date = new Date();
			hdSourceTargetDef.setCreationDate(date);
			hdSourceTargetDef.setLastUpdateDate(date);
			
			SourceTargetDef hstd = hdSourceTargetDefService.selectByName(hdSourceTargetDef.getName(),
					hdSourceTargetDef.getBusinessType(),hdSourceTargetDef.getMediaType(),hdSourceTargetDef.getSourceTargetId());			
			if(hstd!=null){
				this.easyui_outJsonByErrorMsg("名称已经存在！");
				return;
			}
			int flag=hdSourceTargetDefService.updateByPrimaryKeySelective(hdSourceTargetDef);
			if(1==flag){
				this.easyui_outJsonByMsg("更新成功");	 
			}else{
				this.easyui_outJsonByErrorMsg("更新失败: 目标被使用!");
			}
		}catch(Exception e){
			this.easyui_outJsonByMsg("更新失败");
			e.printStackTrace();
		}
	}	
	/**
	 * 删除	  
	 * @param id
	 */
	@RequestMapping("/deleteByPrimaryKey")
	public void deleteByPrimaryKey(@RequestParam(required=true,defaultValue="") String id){
		int flag=hdSourceTargetDefService.deleteByPrimaryKey(id);
		if(flag>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败: 数据被使用");
		}
	}
	/**
	 * 测试连接数据库源
	 * @param hdSouceTargetDef
	 */
	@RequestMapping("/linkDataPool")
	public void linkDataPool(SourceTargetDef hdSouceTargetDef){
			
		DbLink dbLink = hdSourceTargetDefService.linkDataPool(hdSouceTargetDef);
		this.easyui_outJson(dbLink);
			
	}
	
	/**
	 * 检索授权用户
	 */
	@RequestMapping("/selectWarrantUser")
	public void selectWarrantUser(@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="")String id){
		
		PageHelper.startPage(page, rows);
		List<Users> list = hdSourceTargetDefService.selectWarrantUser(id);
		PageInfo<Users> pi = new PageInfo<Users>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"",null);
	}
	/**
	 * 测试连接文件源
	 * @param hdSouceTargetDef
	 */
	@RequestMapping("/linkFtpOrNas")
	public void linkFtpOrNas(SourceTargetDef hdSouceTargetDef){
			DbLink  dbLink = new  DbLink();
		try{
			dbLink = hdSourceTargetDefService.linkFtpOrNas(hdSouceTargetDef);
		}catch(NullPointerException e){
			e.printStackTrace();
		}
		this.easyui_outJson(dbLink);
	}
	
	/**
	 * 测试连接Hdfs
	 * @param hdSouceTargetDef
	 */
	@RequestMapping("/linkHdfs")
	public void linkHdfs(SourceTargetDef hdSouceTargetDef){
			DbLink  dbLink = new  DbLink();
		try{
			dbLink = hdSourceTargetDefService.linkHdfs(hdSouceTargetDef);
		}catch(NullPointerException e){
			e.printStackTrace();
		}
		this.easyui_outJson(dbLink);
	}
	
	//创建catalog
	public void createCatalog(SourceTargetDef hdSourceTargetDef){
		try{
			String codepage = "";
			String db2_environment_path = "";
			if(hdSourceTargetDef.getDataBase().equalsIgnoreCase("DB2")){
				ParametersMapper parameterMapper= (ParametersMapper) SpringUtil.getBean("parametersMapper");
				String isZXYH =  parameterMapper.getValueByCode("isZXYH");
				if(isZXYH!=null&&!isZXYH.equalsIgnoreCase("")){
					if(isZXYH.equalsIgnoreCase("Y")){
						//中信银行
						Constant.isZXYH=true;
						codepage = parameterMapper.getValueByCode("DB2_CODEPAGE");
						db2_environment_path = parameterMapper.getValueByCode("db2_client_name");
					}else{
						Constant.isZXYH=false;
					}
				}
				
			}
			
			if(hdSourceTargetDef.getDataBase().equalsIgnoreCase("DB2")){
				String fileNameString = "";
				if(null != super.request){
					fileNameString = super.request.getSession().getServletContext().getRealPath("/")+"zxshell/"+hdSourceTargetDef.getAttribute1()+".sh";	
				}else{
					fileNameString = hdSourceTargetDef.getAttribute2()+hdSourceTargetDef.getAttribute1()+".sh";
				}
				String strLineSp = "\n";
				StringEncrypter stringEncrypter = new StringEncrypter("DESede");
				StringBuffer sb = new StringBuffer(); 
				//sb.append(". ~/.bash_profile").append(strLineSp);
				 db2_environment_path =  ParamUtil.getParamValue("db2_client_name");
				
				sb.append("source "+db2_environment_path).append(strLineSp);
				String dataBaseNameAlias=Helper.getAliasDataBaseName(hdSourceTargetDef.getDatabaseName());
				if("TARGET".equalsIgnoreCase(hdSourceTargetDef.getBusinessType())){
	
					sb.append("db2 uncatalog db "+hdSourceTargetDef.getAttribute1()+strLineSp);
					sb.append("db2 uncatalog node "+hdSourceTargetDef.getAttribute1()+strLineSp);
					sb.append("db2 catalog tcpip node "+hdSourceTargetDef.getAttribute1()+" remote "+hdSourceTargetDef.getIpAddress()+" server "+ hdSourceTargetDef.getPortNumber() +strLineSp);
					sb.append("db2 catalog db "+hdSourceTargetDef.getDatabaseName()+" as "+hdSourceTargetDef.getAttribute1()+" at node "+hdSourceTargetDef.getAttribute1() +strLineSp);
					
				}else{
					
					sb.append("db2 uncatalog db "+hdSourceTargetDef.getAttribute1()+strLineSp);
					sb.append("db2 uncatalog node "+hdSourceTargetDef.getAttribute1()+strLineSp);
					sb.append("db2 catalog tcpip node "+hdSourceTargetDef.getAttribute1()+" remote "+hdSourceTargetDef.getIpAddress()+" server "+ hdSourceTargetDef.getPortNumber() +strLineSp);
					sb.append("db2 catalog db "+hdSourceTargetDef.getDatabaseName()+" as "+hdSourceTargetDef.getAttribute1()+" at node "+hdSourceTargetDef.getAttribute1() +strLineSp);
				}
				
				sb.append("db2 terminate" +strLineSp);
				
				
				String fileCharset = hdSourceTargetDef.getFileCharset();
				if(fileCharset != null && !fileCharset.trim().equals("") ){
					if(fileCharset.equals("UTF-8")){
						codepage = "codepage=1208";
					}else if(fileCharset.equals("GBK")){
						codepage = "codepage=1386";
					}else if(fileCharset.equals("ISO8859-1")){
						codepage = "codepage=819";
					}
					
					
				}else{
					codepage = "codepage=1208";
				}
				
				logger.info("fileCharset=:"+fileCharset+"|"+codepage);
				
				
				sb.append("db2 set DB2CODEPAGE="+codepage.substring(codepage.indexOf("=")+1) +strLineSp);
				sb.append("db2 terminate" +strLineSp);
				sb.append("db2 connect to "+hdSourceTargetDef.getAttribute1()+" user "+hdSourceTargetDef.getDatabaseUser()+" using '" +stringEncrypter.decrypt(hdSourceTargetDef.getDatabasePassword())+"'");
				File file = new File(fileNameString);
				logger.info("---------文件路径--------"+fileNameString);
				if(file.exists()){
					file.delete();
					file.createNewFile();
					logger.info("删除原有shell脚本并重建shell脚本");
				}else{
					file.createNewFile();
					logger.info("新建shell脚本");
				}
				OutputStream os = new FileOutputStream(file);
				logger.info("----------脚本命令-------------"+sb.toString().replace(stringEncrypter.decrypt(hdSourceTargetDef.getDatabasePassword()), "******"));
				os.write(sb.toString().getBytes());
				os.flush();
				os.close(); 
				//String[] cmd = { "/bin/sh", "-c", "sh "+fileNameString  };
				// 执行Shell命令
			   //Process process = Runtime.getRuntime().exec(cmd); //漏洞修复不再执行240821
				Process process = null;
	           BufferedReader input = new BufferedReader(new InputStreamReader(process.getInputStream()));  
	           String line = ""; 
	           StringBuffer resultMessage = new StringBuffer();
	           while ((line = input.readLine()) != null) {  
	        	   resultMessage.append(line);
	           }  	           
	           logger.info("返回结果 : "+resultMessage.toString());
	           input.close(); 
	           String result = resultMessage.toString();
	           if(!ContantsUtils.isDb2Client){
		           if(result.contains("The CATALOG DATABASE command completed successfully")){
		        	   logger.info("db2 catalog成功!>>>>>>>"+hdSourceTargetDef.getDatabaseName());
		        	   ContantsUtils.isDb2Client=true;
		           }	
	           }
	           if(resultMessage.toString().contains("Character conversion from the source code page")){
	        	   
	        	   
	        	   String fileNameString1 = "";
					
					
					if(null != super.request){
						fileNameString1 = super.request.getSession().getServletContext().getRealPath("/")+"zxshell/"+hdSourceTargetDef.getAttribute1()+".sh";	
					}else{
						fileNameString1 = hdSourceTargetDef.getAttribute2()+hdSourceTargetDef.getAttribute1()+".sh";
					}
					
					StringEncrypter stringEncrypter1 = new StringEncrypter("DESede");
					StringBuffer sb1 = new StringBuffer("db2 uncatalog db "+hdSourceTargetDef.getAttribute1());
					sb1.append(strLineSp);
					sb1.append("db2 uncatalog node "+hdSourceTargetDef.getAttribute1()+strLineSp);
					sb1.append("db2 catalog tcpip node "+hdSourceTargetDef.getAttribute1()+" remote "+hdSourceTargetDef.getIpAddress()+" server "+ hdSourceTargetDef.getPortNumber() +strLineSp);
					sb1.append("db2 catalog db "+hdSourceTargetDef.getDatabaseName()+" as "+hdSourceTargetDef.getAttribute1()+" at node "+hdSourceTargetDef.getAttribute1() +strLineSp);
					
					
					sb1.append("db2 terminate" +strLineSp);
					sb1.append("db2set DB2CODEPAGE=819" +strLineSp);
					sb1.append("db2 terminate" +strLineSp);
					sb1.append("db2 connect to "+hdSourceTargetDef.getAttribute1()+" user "+hdSourceTargetDef.getDatabaseUser()+" using '" +stringEncrypter.decrypt(hdSourceTargetDef.getDatabasePassword())+"'");
					File file1 = new File(fileNameString1);
					logger.info("---------文件路径--------"+fileNameString1);
					if(file1.exists()){
						file1.delete();
						file1.createNewFile();
						logger.info("删除原有shell脚本并重建shell脚本");
					}else{
						file1.createNewFile();
						logger.info("新建shell脚本");
					}
					OutputStream os1 = new FileOutputStream(file);
					logger.info("----------脚本命令-------------"+sb1.toString());
					os1.write(sb1.toString().getBytes());
					os1.flush();
					os1.close();
					//String[] cmd1 = { "/bin/sh", "-c", "sh "+fileNameString1  };
					// 执行Shell命令
				 //  Process process1 = Runtime.getRuntime().exec(cmd1); 漏洞修复不再执行240821
				   Process process1 = null;
		           BufferedReader input1 = new BufferedReader(new InputStreamReader(process1.getInputStream()));  
		           String line1 = ""; 
		           StringBuffer resultMessage1 = new StringBuffer();
		           while ((line1 = input1.readLine()) != null) {  
		        	   resultMessage1.append(line1);
		           }  
		           logger.info("返回结果 : "+resultMessage1.toString());
		           if(!ContantsUtils.isDb2Client){
			           if(result.contains("The CATALOG DATABASE command completed successfully")){
			      
		           
		         //  if(true){
		        //	   if(true){
		           			logger.info("db2 catalog成功!>>>>>>>"+hdSourceTargetDef.getDatabaseName());
			        	   ContantsUtils.isDb2Client=true;
			           }	
		           }
		           input.close();  
	           }
			}
		}catch(Exception e){
			e.printStackTrace();
		}		
	}
	
	@RequestMapping("spaceView")
	public void spaceView(@RequestParam(required=true) String sourceTargetId){
		List<Map<String,Object>> list = hdSourceTargetDefService.spaceView(sourceTargetId);
		if(null == list){
			this.easyui_Json("获取信息失败");
		}else{
			this.easyui_outPageJsonByMsg(list, list.size(), "", null);
		}
	}
	
	/**
	 * 分页数据库源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourcePage")
	public void getSourcePage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
	
		//PageHelper.startPage(page, rows);
		long startDate = System.currentTimeMillis();
		Users users = super.getLoginUser();
		
		
		name = name==null?name:name.replace("_","\\_");
		List<SourceTargetDef> list = hdSourceTargetDefService.getSourcePage(name,users.getUserId());
		PageInfo<SourceTargetDef> pi = new PageInfo<SourceTargetDef>(list);
		long endDate = System.currentTimeMillis();
		
		logger.info("敏感数据信息用时： "+(endDate-startDate)/1000+"秒！");
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	
	/**
	 * 分页数据库源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSourceArea")
	public void getSourceArea(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String name) throws IOException {  
		
		long startDate = System.currentTimeMillis();
		StringBuffer sumSql = new StringBuffer();
		 sumSql.append("select count(1) count6,hstd.ip_address count5 from hd_source_target_def hstd,hd_scan_task hst,hd_scan_results hsr ");
		 sumSql.append(" where hstd.source_target_id = hst.source_target_id and hst.scan_task_id= hsr.scan_task_id ");
		 sumSql.append(" group by  hstd.ip_address   order by count6 desc limit 15");
		  
		 List<ScanResultCountVo> sumList = scanResultsService.getScanResultCountVoDetails(sumSql.toString());
		 
		 List<ScanResultCountVo> sumList1 = new ArrayList<ScanResultCountVo>();
		 
		 Map<String,String> ip2AreaMap = DictUtil.dicMap.get("IP2AREA");
		 
		 if(null!= sumList && sumList.size()>=1){
			
			 for(ScanResultCountVo vo1 :sumList){
				 ScanResultCountVo newVo = new ScanResultCountVo();
				 String count5 = vo1.getCount5();
				 
				 
				 if(null!=count5&&!"".equals(count5.trim())){
				 }else{
					 count5 = "12*.*.*.1";
				 }
				 
				 
				 String area = (null == ip2AreaMap )?null : ip2AreaMap.get(count5);
				 
				 if(null!=area&&!"".equals(area.trim())){
					 newVo.setCount5(area);
				 }else{
					 newVo.setCount5("其他");
				 }
				 
				/* if(null!=count5&&!"".equals(count5.trim())){
					 newVo.setCount5(count5);
				 }else{
					 newVo.setCount5("本地");
				 }*/
				 
				 newVo.setCount6(vo1.getCount6());
				 sumList1.add(newVo);
			 }
		 }
		
		//PageHelper.startPage(page, rows);
		
		Users users = super.getLoginUser();
		
		name = name==null?name:name.replace("_","\\_");
		PageInfo<ScanResultCountVo> pi = new PageInfo<ScanResultCountVo>(sumList1);
		
		
		long endDate = System.currentTimeMillis();
		
		logger.info("敏感数据地理分布"+(endDate-startDate)/1000+"秒！");
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	
}
