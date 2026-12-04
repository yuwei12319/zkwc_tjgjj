package com.zhhr.util;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
/**
 * author:zcy
 * desc：得到spring配置的bean类
 * */
public class SpringUtil implements ApplicationContextAware{

	private static ApplicationContext context = null; 
	private static SpringUtil springtools = null;
	
	public synchronized static SpringUtil init(){ 
		if(null == springtools){ 
			springtools = new SpringUtil(); 
		} 
		    return springtools; 
	} 



	public synchronized static Object getBean(String beanName) { 
	   return context.getBean(beanName); 
	}


	public void setApplicationContext(ApplicationContext applicationContext)
			throws BeansException {
		 context = applicationContext; 	
	} 

}
