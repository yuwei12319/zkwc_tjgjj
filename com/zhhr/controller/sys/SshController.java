package com.zhhr.controller.sys;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;

import javax.annotation.Resource;

import org.apache.log4j.Logger;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import com.core.utils.FileSender;
import com.core.utils.ShellUtils;
import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.jcraft.jsch.JSchException;
import com.jcraft.jsch.Session;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.Ssh;
import com.zhhr.entity.Users;
import com.zhhr.entity.UsersGroup;
import com.zhhr.service.SshService;
import com.zhhr.util.UUIDUtil;

@Controller
@RequestMapping("/ssh")
public class SshController extends BaseController {
	
	public static Logger logger = Logger.getLogger(SshController.class);

	private static final long serialVersionUID = 1L;
	@Resource
	private SshService SshService;
	
	/**
	 * 分页数据库源
	 * @param page当前页
	 * @param rows显示条数
	 * @param name名称
	 * @throws IOException
	 */
	@RequestMapping("/getSshPage")
	public void getSshPage(
			@RequestParam(required=true,defaultValue="1") Integer page,
			@RequestParam(required=true,defaultValue="10") Integer rows,
			@RequestParam(required=false,defaultValue="") String shellName) throws IOException {  
	
		PageHelper.startPage(page, rows);
		Users users = super.getLoginUser();
		UsersGroup usersGroup =  getUsersGroup();
		
		if(usersGroup.getUserGroupName().equals("超级用户组")){
		List<Ssh> list = SshService.getSshPage(shellName);
		PageInfo<Ssh> pi = new PageInfo<Ssh>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
		}else{
		List<Ssh> list = SshService.getSshPage(shellName,users);
		PageInfo<Ssh> pi = new PageInfo<Ssh>(list);
		this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
		}
		//List<Ssh> list = SshService.getSshPage(shellName);
		//List<Ssh> list = SshService.getSshPage(shellName,users);
		//PageInfo<Ssh> pi = new PageInfo<Ssh>(list);
		//this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(),"","yyyy-MM-dd HH:mm:ss");
	}
	
		
	/**
	 * 通过Id查询
	 * @param id
	 */
	@RequestMapping("/querySshById") 
	@ResponseBody
	public Ssh querySshById(@RequestParam(required=true,defaultValue="") String sshId){
		Ssh ssh = SshService.selectByPrimaryKey(sshId);
		StringEncrypter stringEncrypter;
		try {
			stringEncrypter = new StringEncrypter("DESede");
			ssh.setFtpPass(stringEncrypter.decrypt(ssh.getFtpPass()));
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return ssh;
		//this.easyui_outJson(ssh);
	}	
	  
	/**
	 * 添加  
	 */
	@RequestMapping("/addSsh") 
	public void addSsh(Ssh ssh,@RequestParam(value = "uploadFile", required = false) MultipartFile file){
		try{
			Ssh ss = SshService.selectBySshName(ssh.getSshName());
			if(ss!=null){
				this.easyui_outJsonByErrorMsg("名称已经存在！");
				return;
			}
			
			if(!file.isEmpty()){
                String oldName = file.getOriginalFilename();
                String[] split = oldName.split("\\.");
                //判断是否为.sh文件
                String extName = split[1]; 
                if(!(extName.equalsIgnoreCase("sh"))){
                	this.easyui_outJsonByErrorMsg("添加失败,上传文件扩展名不支持"+extName+"格式!");
                	return;
                }
                
            }
			Date date = new Date();
			Users user = (Users) session.getAttribute("user");
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			
			ssh.setFtpPass(stringEncrypter.encrypt(ssh.getFtpPass()));
			ssh.setId(UUIDUtil.getUUID());
			ssh.setCreateBy(user.getUserId());
			ssh.setModifyBy(user.getUserId());
			ssh.setCreateDate(date);
			ssh.setModifyDate(date);
			
			
			
			
		  	int flag = SshService.insertSelective(ssh,file);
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
	 * 修改  	
	 */
	@RequestMapping("/updateSsh") 
	public void updateSsh(Ssh ssh,@RequestParam(value = "uploadFile", required = false) MultipartFile file) {
		try{
			if(!file.isEmpty()){
                String oldName = file.getOriginalFilename();
                String[] split = oldName.split("\\.");
                //判断是否为.sh文件
                String extName = split[1]; 
                if(!(extName.equalsIgnoreCase("sh"))){
                	this.easyui_outJsonByErrorMsg("添加失败,上传文件扩展名不支持"+extName+"格式!");
                	return;
                }
                
            }
			Users user = (Users) session.getAttribute("user");
			Date date = new Date();
			ssh.setModifyBy(user.getUserId());
			ssh.setModifyDate(date);
			StringEncrypter stringEncrypter = new StringEncrypter("DESede");
			ssh.setFtpPass(stringEncrypter.encrypt(ssh.getFtpPass()));

//			Ssh ss = SshService.selectBySshName(ssh.getSshName());			
//			if(ss!=null){
//				this.easyui_outJsonByErrorMsg("名称已经存在！");
//				return;
//			}
			int flag=SshService.updateByPrimaryKeySelective(ssh,file);
			if(1==flag){
				this.easyui_outJsonByMsg("更新成功");	 
			}else{
				this.easyui_outJsonByErrorMsg("更新失败!");
			}
		}catch(Exception e){
			e.printStackTrace();
		}
	}
	
	
	/**
	 * 删除	  
	 * @param id
	 */
	@RequestMapping("/delByPrimaryKey")
	public void delByPrimaryKey(@RequestParam(required=true,defaultValue="") String id){
		int flag=SshService.deleteByPrimaryKey(id);
		if(flag>0){
			this.easyui_outJsonByMsg("删除成功");
		}else{
			this.easyui_outJsonByErrorMsg("删除失败!");
		}
	}
	
	/**
	 * 上传脚本	  
	 * @param id
	 */
	@RequestMapping("/upload")
	public void upload(@RequestParam(required=true,defaultValue="") String id){
		
		Ssh ssh = SshService.selectByPrimaryKey(id);
		StringEncrypter stringEncrypter;
		try {
			stringEncrypter = new StringEncrypter("DESede");
			ssh.setFtpPass(stringEncrypter.decrypt(ssh.getFtpPass()));
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		Session session = null;
		boolean isUploaded = false;
		try {
			session = ShellUtils.getSession(ssh.getFtpUser(), ssh.getFtpPass(), ssh.getRemoteIp());
			FileSender  fileSender = new FileSender(session);
			File file = new File(ssh.getShell());
			isUploaded = fileSender.upload(ssh.getRemoteUrl(), file);
		} catch (Exception e) {
			e.printStackTrace();
			this.easyui_outJsonByErrorMsg(e.getMessage());
			return ;
		}finally{
			if(session != null){
				session.disconnect();
			}
		}
		
		if(isUploaded){
			this.easyui_outJsonByMsg("上传成功");
		}else{
			this.easyui_outJsonByErrorMsg("上传失败!");
		}
	}
	
	/**
	 * 上传脚本	  
	 * @param id
	 */
	@RequestMapping("/execShell")
	public void execShell(@RequestParam(required=true,defaultValue="") String id){
		
		Ssh ssh = SshService.selectByPrimaryKey(id);
		String host = ssh.getRemoteIp();
		String userName = ssh.getFtpUser();
		String passwd = ssh.getFtpPass();
		String remoteUrl = ssh.getRemoteUrl();
		String shell = ssh.getShell();
		String shellNm = remoteUrl +"/"+ shell.substring(shell.lastIndexOf("/"));
		StringEncrypter stringEncrypter;
		try {
			stringEncrypter = new StringEncrypter("DESede");
			passwd = stringEncrypter.decrypt(passwd);
		} catch (EncryptionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		try {
			ShellUtils.execCmd("chmod 777 "+shellNm+";sh "+shellNm, userName, passwd, host);
		} catch (JSchException e) {
			this.easyui_outJsonByErrorMsg(e.getMessage());
			e.printStackTrace();
			return;
		}
			
		this.easyui_outJsonByMsg("脚本已执行!");
	}
	
}
