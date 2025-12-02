# VertexCRM - Project Functionality Overview

## 📌 Project Description
VertexCRM is a **Multi-Tenant Customer Relationship Management (CRM) System** built with a modern tech stack. It enables organizations to manage customer relationships, track sales pipelines, and streamline business operations through an intuitive web interface.

---

## 🎯 Core Functionalities

### 1. **Authentication & Authorization**
- User registration with organization setup
- Secure login with JWT token-based authentication
- Role-based access control (RBAC)
- Multi-level permission management
- Password encryption and validation

### 2. **Multi-Tenancy Architecture**
- Complete data isolation per organization
- Organization-specific dashboards and data access
- Automatic organization context in JWT tokens
- Organization members management

### 3. **Lead Management**
- Create, read, update, and delete leads
- Lead verification status tracking
- Lead-to-contact conversion capabilities
- Activity history for leads
- Lead assignment and tracking

### 4. **Contact Management**
- Centralized contact database
- Link contacts to accounts/organizations
- Contact information management (email, phone, address)
- Interaction history tracking
- Contact categorization and segmentation

### 5. **Account Management**
- Customer account creation and maintenance
- Account hierarchy and relationships
- Account-contact associations
- Account activity timeline
- Business intelligence data per account

### 6. **Deal/Sales Pipeline Management**
- Track sales opportunities from creation to close
- Deal stages and status management
- Deal value and forecast tracking
- Sales pipeline visualization
- Deal assignment and ownership
- Revenue forecasting

### 7. **Activity Management**
- Log interactions with leads, contacts, and accounts
- Activity types and categorization
- Activity timeline and history
- Task-based activities
- Automated activity tracking

### 8. **Task & Workflow Management**
- Create and assign tasks to team members
- Task scheduling and deadline management
- Task status tracking
- Task prioritization
- Team collaboration features

### 9. **Role & Permission Management**
- Define custom roles for organizations
- Granular permission control
- Access control gate for sensitive features
- Role-based route protection (frontend)
- Permission-based UI rendering

### 10. **Member & Team Management**
- Add organization members
- Assign roles to members
- Member activity tracking
- Team collaboration tools
- Member performance analytics

### 11. **RBAC Dashboard**
- Role-based analytics dashboard
- Permission-specific data visualization
- User-specific metrics and insights
- Organization performance KPIs
- Real-time data analytics

### 12. **Support Management**
- Support request creation and tracking
- Support ticket management
- Customer support communication
- Issue resolution workflow
- Support analytics

### 13. **Advanced Analytics & Reporting**
- Real-time dashboard with key metrics
- Sales performance analytics
- Lead conversion tracking
- Revenue analytics and forecasting
- Custom report generation

---

## 🏗 Technical Architecture

### **Frontend Stack**
- **Framework**: React.js with Vite
- **Styling**: Tailwind CSS + PostCSS
- **State Management**: React Context API
- **Authentication**: JWT token management
- **Routing**: React Router
- **UI Components**: Lucide React icons
- **API Communication**: Axios

### **Backend Stack**
- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **Database**: PostgreSQL
- **ORM**: JPA/Hibernate
- **Security**: Spring Security + JWT
- **Authentication**: JWT (JJWT)
- **Validation**: Spring Validation
- **Email**: Spring Mail

### **Database Structure**
- **Organizations**: Multi-tenant root entity
- **Members**: Users with organization association
- **Leads**: Prospective customers
- **Contacts**: Customer contact information
- **Accounts**: Customer organizations
- **Deals**: Sales opportunities
- **Activities**: Interaction records
- **Roles & Permissions**: Access control

---

## 🚀 Key Features by Component

### **Dashboard**
- At-a-glance KPIs and metrics
- Quick actions for common tasks
- Recent activity feeds
- Sales pipeline overview

### **Leads Module**
- Lead capture and management
- Lead source tracking
- Lead verification workflow
- Lead scoring (if implemented)

### **Contacts Module**
- Full contact lifecycle management
- Contact history and interactions
- Bulk contact operations
- Contact search and filtering

### **Accounts Module**
- Account creation and maintenance
- Account relationship mapping
- Account health scoring
- Account-level analytics

### **Deals Module**
- Sales pipeline visualization
- Deal stage progression
- Revenue tracking
- Deal forecasting

### **Activities Module**
- Log calls, emails, meetings
- Activity categorization
- Interaction timeline
- Activity search and filtering

### **Members Module**
- Team member management
- Role assignment
- Member permissions
- Team performance tracking

### **Organizations Module**
- Multi-organization support
- Organization settings management
- Organization performance metrics
- Organization data management

### **Security & Permissions**
- Permission-based data access
- Role-based UI elements
- Protected routes
- Secure data transmission

---

## 💼 Business Value

✅ **Increased Productivity** - Automate CRM workflows and reduce manual data entry  
✅ **Better Sales Management** - Visualize and manage entire sales pipeline  
✅ **Enhanced Collaboration** - Team members work together with shared access and permissions  
✅ **Data-Driven Decisions** - Real-time analytics and reporting  
✅ **Scalable Solution** - Multi-tenant architecture supports business growth  
✅ **Enterprise Security** - Role-based access control and data isolation  
✅ **Customer Insights** - 360-degree view of customer interactions and history  

---

## 📦 Technology Summary

| Layer | Technology |
|-------|-----------|
| **Frontend** | React.js, Vite, Tailwind CSS |
| **Backend** | Spring Boot, Java 17, JWT |
| **Database** | PostgreSQL |
| **Authentication** | JWT Tokens, Spring Security |
| **Architecture** | Multi-Tenant, RESTful API |

---

## 🔒 Security Features

- JWT-based stateless authentication
- Role-based access control (RBAC)
- Multi-tenant data isolation
- Password encryption
- CORS protection
- Request validation and sanitization
- Permission-based endpoint access

---

## 📊 Analytics & Reporting

- Real-time performance dashboards
- Sales forecasting analytics
- Lead conversion tracking
- Deal pipeline analytics
- Team performance metrics
- Custom report generation
- Exportable data views

---

## 🎓 Use Cases

1. **Sales Teams** - Manage leads, contacts, and deals efficiently
2. **Account Managers** - Maintain customer relationships and account health
3. **Sales Managers** - Monitor team performance and pipeline health
4. **Enterprise Organizations** - Scale CRM across multiple departments/teams
5. **Support Teams** - Track and resolve customer support requests
6. **Management** - Data-driven insights for business decisions

---

## ✨ Summary

VertexCRM is a comprehensive, enterprise-ready CRM solution designed for organizations to manage customer relationships, streamline sales processes, and drive business growth through intelligent data management, analytics, and team collaboration features.
