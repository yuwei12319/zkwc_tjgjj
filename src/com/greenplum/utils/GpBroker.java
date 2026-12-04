package com.greenplum.utils;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import com.core.utils.StringEncrypter;
import com.core.utils.StringEncrypter.EncryptionException;
import com.zhhr.dao.SourceTargetDefMapper;
import com.zhhr.entity.SourceTargetDef;
import com.zhhr.util.SpringUtil;

public class GpBroker {
	/**
	 * 根据sourceTargetId得到gp数据源连接
	 * @param sourceTargetId
	 * @return
	 * @throws EncryptionException
	 * @throws ClassNotFoundException
	 * @throws SQLException
	 */
	public Connection getConnectionBySourceTargetId(String sourceTargetId) throws EncryptionException, ClassNotFoundException, SQLException{
		SourceTargetDefMapper stdm = (SourceTargetDefMapper)SpringUtil.getBean("sourceTargetDefMapper");
		SourceTargetDef std = stdm.selectByPrimaryKey(sourceTargetId);

		String url = "jdbc:postgresql://" + std.getIpAddress() + ":" + std.getPortNumber() + "/" + std.getDatabaseName();
		String user = std.getDatabaseUser();
		StringEncrypter stringEncrypter = new StringEncrypter("DESede");
		String pass = stringEncrypter.decrypt(std.getDatabasePassword());
		Connection connection = DriverManager.getConnection(url, user, pass);
		
		return connection;
		
	}

}
