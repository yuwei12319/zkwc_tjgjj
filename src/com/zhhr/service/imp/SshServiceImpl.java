package com.zhhr.service.imp;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;

import javax.annotation.Resource;

import org.apache.commons.lang.StringUtils;
import org.apache.log4j.Logger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.zhhr.dao.SshMapper;
import com.zhhr.entity.Ssh;
import com.zhhr.entity.Users;
import com.zhhr.service.SshService;
import com.zhhr.util.ParamUtil;
@Service("SshService")
public class SshServiceImpl implements SshService {
	
	private Logger logger = Logger.getLogger(SshServiceImpl.class);
	
	@Resource
	private SshMapper sshMapper;
	
	/**
	 * 删除
	 */
	@Transactional
	public int deleteByPrimaryKey(String sshId) {
		
		return sshMapper.deleteByPrimaryKey(sshId);
	}
	
    /**
     * 通过ID查询
     */
	public Ssh selectByPrimaryKey(String sshId) {

		return sshMapper.selectByPrimaryKey(sshId);
	}
	
	 public Ssh selectBySshName(String sshName){
		 return sshMapper.selectBySshName(sshName);
	 }
	
	/* 
	 * 分页查询
	 */
	@Override
	public List<Ssh> getSshPage(String shellName) {
		return sshMapper.getSshPage(shellName);
	}
	
	/* 
	 * 添加
	 */
	@Override
	@Transactional
	public int insert(Ssh record) {
		return sshMapper.insert(record);
	}
	/* 
	 * 添加
	 */
	@Override
	@Transactional
	public int insertSelective(Ssh record,MultipartFile file) {
		if(!file.isEmpty()){
			
			String localeUrl = ParamUtil.getParamValue("SSH_LOCALE_URL");
	        if(StringUtils.isEmpty(localeUrl))
				localeUrl = "/usr/tmp";
	        com.core.utils.FileUtils.mkDir(localeUrl);
	        record.setShell(localeUrl +"/"+ file.getOriginalFilename());
	        writeFile(record.getShell(), file);
        }
		return sshMapper.insertSelective(record);
	}
	
	/* 
	 * 修改
	 */
	@Override
	@Transactional
	public int updateByPrimaryKeySelective(Ssh record,MultipartFile file) {
		if(!file.isEmpty()){
			
			String localeUrl = ParamUtil.getParamValue("SSH_LOCALE_URL");
	        if(StringUtils.isEmpty(localeUrl))
				localeUrl = "/usr/tmp";
	        com.core.utils.FileUtils.mkDir(localeUrl);
	        record.setShell(localeUrl +"/"+ file.getOriginalFilename());
	        writeFile(record.getShell(), file);
        }
		return sshMapper.updateByPrimaryKeySelective(record);
	}
	
	
    public void writeFile(String path,MultipartFile file) {  
        InputStream ins = null;
        
    	FileOutputStream out = null;
         try {
        	 ins = file.getInputStream();
			 out = new FileOutputStream(path);
			 byte[] b = new byte[1024];
			 int n=0;
			 while((n=ins.read(b))!=-1){
			     out.write(b, 0, n);
			 }
			 
			 ins.close();
			 out.close();
		} catch (FileNotFoundException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}finally{
			try {
				if(out!=null){
					out.close();
					out = null;
				}
				if(ins!=null){
					ins.close();
					ins = null;
				}
			} catch (Exception e) {
				e.printStackTrace();
			}
		}
    }  
    
	/* 
	 * 分页查询
	 */
	@Override
	public List<Ssh> getSshPage(String shellName,Users user) {
		return sshMapper.getSshPageByCreateBy(shellName,user.getUserId());
	}
}
