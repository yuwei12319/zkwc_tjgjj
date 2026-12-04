package com.zhhr.controller.sys;

import com.github.pagehelper.PageInfo;
import com.zhhr.controller.BaseController;
import com.zhhr.entity.UsersSync;
import com.zhhr.service.UsersSyncService;
import com.zhhr.vo.UserAndGroup;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.annotation.Resource;

@Controller
@RequestMapping("/sys/users/sync")

/**
 * 用户登陆，增删改查控制层类
 */
public class UsersSyncController  extends BaseController {

    @Resource
    private UsersSyncService usersSyncService;
    /**
     * 查询用户同步信息
     * @param page
     * @param rows
     */
    @RequestMapping("/list")
    public void getUsersPage(@RequestParam(required=true,defaultValue="1") Integer page, @RequestParam(required=true,defaultValue="10") Integer rows){
        PageInfo<UsersSync> pi = usersSyncService.selectAllInfo(page,rows);
        this.easyui_outPageJsonByMsg(pi.getList(), pi.getTotal(), "", "yyyy-MM-dd HH:mm:ss");
    }
}
