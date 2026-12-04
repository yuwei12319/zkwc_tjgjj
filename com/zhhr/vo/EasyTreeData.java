package com.zhhr.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * @author zhhr 定义EasyUI树的相关数据，方便控制器生成Json数据进行传递
 */
public class EasyTreeData {
	private String id;
	// 节点名称
	public String text;
	// 是否展开
	public String state;
	// 子节点集合
	public List<EasyTreeData> children;
	//是否根节点
	private boolean whetherRoot;
	//上一级节点目录
	private String highCatalog;
	public String getHighCatalog() {
		return highCatalog;
	}
	public void setHighCatalog(String highCatalog) {
		this.highCatalog = highCatalog;
	}
	public boolean isWhetherRoot() {
		return whetherRoot;
	}
	public void setWhetherRoot(boolean whetherRoot) {
		this.whetherRoot = whetherRoot;
	}
	public String getId() {
		return id;
	}
	public void setId(String id) {
		this.id = id;
	}
	public String getText() {
		return text;
	}
	public void setText(String text) {
		this.text = text;
	}
	public String getState() {
		return state;
	}
	public void setState(String state) {
		this.state = state;
	}
	public List<EasyTreeData> getChildren() {
		return children;
	}
	public void setChildren(List<EasyTreeData> children) {
		this.children = children;
	}
	
	
}