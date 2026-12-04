package com.zhhr.entity;

import java.util.List;

public class UserAndOrganization {
    private List<Users> users;
    private List<Organization> organizations;

    public List<Users> getUsers() {
        return users;
    }

    public void setUsers(List<Users> users) {
        this.users = users;
    }

    public List<Organization> getOrganizations() {
        return organizations;
    }

    public void setOrganizations(List<Organization> organizations) {
        this.organizations = organizations;
    }
}
