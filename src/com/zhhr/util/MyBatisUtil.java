package com.zhhr.util;

import java.io.IOException;
import java.io.Reader;

import org.apache.ibatis.io.Resources;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;

import com.zhhr.dao.DictionaryMapper;
import com.zhhr.entity.Dictionary;


/**
 * @author Administrator
 * 得到 mybatis mapper类
 *
 */
public class MyBatisUtil {

    private static SqlSessionFactory ssf;
    static{
        String resource = "mybatis-config_test.xml";
        Reader reader;
        try {
            reader = Resources.getResourceAsReader(resource);
            ssf = new SqlSessionFactoryBuilder().build(reader);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
     
    /**
     * 获取SqlSessionFactory
     * @return
     */
    public static SqlSessionFactory getSqlSessionFactory(){
         
        return ssf;
    }
     
    /**
     * 关闭Session
     * @param session
     */
    public static void closeSession(SqlSession session){
         
        if(null!=session){
            session.close();
        }
    }
    
	public static void main(String[] args) {
		SqlSession session=MyBatisUtil.getSqlSessionFactory().openSession(true);
		DictionaryMapper dm = (DictionaryMapper) session.getMapper(com.zhhr.dao.DictionaryMapper.class);
		Dictionary dict=dm.selectByPrimaryKey("a53f2edda7c74cea9aea3927b3c794dc");

		MyBatisUtil.closeSession(session);
		

	}
}
