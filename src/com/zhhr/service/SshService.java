package com.zhhr.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.zhhr.entity.Ssh;
import com.zhhr.entity.Users;

public interface SshService {
	/**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<Ssh> getSshPage(String name);
	
	/**
	 * 删除
	 * @return
	 */
    public int deleteByPrimaryKey(String Id);

    public int insert(Ssh record);
    /**
     * 添加
     * @param record
     * @return
     */
    public int insertSelective(Ssh record,MultipartFile file);
    /**
     * 通过ID查询
     * @return
     */
    public Ssh selectByPrimaryKey(String Id);
    
    /**
     * 通过名称查询
     * @return
     */
    public Ssh selectBySshName(String sshName);
    /**
     * 修改
     */
    public int updateByPrimaryKeySelective(Ssh record,MultipartFile file);
    
    /**
	 * 分页查询
	 * @param name
	 * @return
	 */
	public List<Ssh> getSshPage(String name,Users user);

   
}
